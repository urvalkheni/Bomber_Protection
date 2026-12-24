package com.smsshield.core.engine;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.AnomalyDetector;
import com.smsshield.core.detection.BurstDetector;
import com.smsshield.core.detection.CampaignDetector;
import com.smsshield.core.detection.CriticalMessageDetector;
import com.smsshield.core.detection.EntropyAnalyzer;
import com.smsshield.core.detection.SenderAnalyzer;
import com.smsshield.core.detection.TemplateAnalyzer;
import com.smsshield.core.model.DetectionContext;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.normalization.SenderNormalizer;
import com.smsshield.core.normalization.TemplateHasher;
import com.smsshield.core.otp.OtpClassifier;
import com.smsshield.core.otp.OtpGroupManager;
import com.smsshield.core.policy.DecisionPolicy;
import com.smsshield.core.policy.EscalationPolicy;
import com.smsshield.core.policy.TrustPolicy;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.StateRepository;
import com.smsshield.core.ports.TrustContextPort;
import com.smsshield.core.scoring.ConfidenceScorer;
import com.smsshield.core.scoring.RiskScorer;
import com.smsshield.core.scoring.TrustScorer;
import com.smsshield.core.state.EngineStateSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;

/**
 * Platform-independent orchestrator for {@code shield-core}.
 * Supports durable state hydration and crash/restart recovery via {@link StateRepository}.
 */
public final class CoreShieldEngine {
    private static final int MAX_PERSISTED_RECENT_EVENTS = 200;
    private static final long BACKWARD_CLOCK_JUMP_THRESHOLD_MS = 60_000L;
    private static final long STALE_OFFLINE_GAP_MS = 24L * 60L * 60L * 1000L;

    private final DetectionConfig config;
    private final BurstDetector burstDetector = new BurstDetector();
    private final EntropyAnalyzer entropyAnalyzer = new EntropyAnalyzer();
    private final SenderAnalyzer senderAnalyzer = new SenderAnalyzer();
    private final TemplateAnalyzer templateAnalyzer = new TemplateAnalyzer();
    private final CampaignDetector campaignDetector = new CampaignDetector();
    private final CriticalMessageDetector criticalMessageDetector = new CriticalMessageDetector();
    private final AnomalyDetector anomalyDetector = new AnomalyDetector();
    private final OtpGroupManager otpGroupManager = new OtpGroupManager();
    private final RiskScorer riskScorer = new RiskScorer();
    private final TrustScorer trustScorer = new TrustScorer();
    private final ConfidenceScorer confidenceScorer = new ConfidenceScorer();
    private final EscalationPolicy escalationPolicy = new EscalationPolicy();
    private final DecisionPolicy decisionPolicy = new DecisionPolicy();
    private final TrustPolicy trustPolicy = new TrustPolicy();

    private final Deque<EngineStateSnapshot.RecentEventRecord> recentEvents = new ArrayDeque<>();
    private boolean hydrated = false;
    private long lastEventTimestampMs = 0L;

    public CoreShieldEngine(DetectionConfig config) {
        this.config = config == null ? DetectionConfig.defaults() : config;
    }

    public synchronized ShieldDecision evaluate(SmsEvent event, TrustContextPort trustPort,
                                                 ReputationRepository reputationRepo,
                                                 CampaignRepository campaignRepo) {
        return evaluate(event, trustPort, reputationRepo, campaignRepo, null);
    }

    public synchronized ShieldDecision evaluate(SmsEvent event, TrustContextPort trustPort,
                                                 ReputationRepository reputationRepo,
                                                 CampaignRepository campaignRepo,
                                                 StateRepository stateRepo) {
        long nowMs = event.timestampMs;
        hydrateIfNeeded(stateRepo, trustPort, nowMs);
        handleClockOrOfflineJump(nowMs, trustPort);

        if (!trustPort.isShieldOn()) {
            return ShieldDecision.allow(
                escalationPolicy.getCurrentEscalation(),
                false,
                "UNKNOWN",
                "",
                "",
                config.configVersion
            );
        }

        String safeSender = event.sender;
        String safeBody = event.body;

        String cluster = SenderNormalizer.clusterKey(safeSender);
        String messageHash = TemplateHasher.messageHash(safeBody);
        String safeSimContext = TemplateHasher.sanitizeSimContext(event.simContext);
        String serviceIdentity = SenderNormalizer.resolveServiceIdentity(safeBody, safeSender, cluster);
        String otpGroupKey = TemplateHasher.buildOtpGroupKey(messageHash, serviceIdentity, safeSimContext);
        String campaignId = TemplateHasher.buildCampaignId(
            messageHash, serviceIdentity, safeSimContext, nowMs, config.window120sMs
        );

        burstDetector.record(cluster, nowMs, config);
        templateAnalyzer.record(otpGroupKey, safeSender, safeBody, nowMs, config);
        entropyAnalyzer.record(safeSender, nowMs, config);
        recordRecentEvent(safeSender, cluster, otpGroupKey, nowMs);

        int globalCount60 = burstDetector.globalCount60();
        int globalCount120 = burstDetector.globalCount120();
        int globalCount300 = burstDetector.globalCount300();
        int clusterCount120 = burstDetector.clusterCount120(cluster);
        int templateCount120 = Math.max(
            templateAnalyzer.templateCount120(otpGroupKey),
            templateAnalyzer.nearTemplateCount(safeBody, nowMs, config)
        );
        int templateUniqueSenders = templateAnalyzer.uniqueTemplateSenders(otpGroupKey, nowMs, config);

        EntropyAnalyzer.EntropySnapshot entropy = entropyAnalyzer.snapshot(nowMs, config);
        double entropyRatio = entropy.totalEvents == 0
            ? 0.0d
            : (double) entropy.uniqueSenders / (double) entropy.totalEvents;

        int reputationRisk = reputationRepo.loadClusterRisk(cluster);
        boolean hasOtpToken = OtpClassifier.containsOtpToken(safeBody);
        boolean hasDomain = TemplateHasher.containsDomain(safeBody);
        boolean enterpriseSender = SenderNormalizer.isEnterpriseSenderFormat(safeSender);

        boolean trustedByWhitelist = trustPort.isWhitelisted(safeSender);
        boolean trustedByLearned = trustPort.isLearnedTrustedSender(safeSender);
        boolean trustedByContact = trustPort.isContact(safeSender);
        boolean trustedByKnownService = SenderNormalizer.isKnownServiceSender(safeSender, cluster);
        boolean userRequestedOtp = hasOtpToken && trustPort.isExpectOtpWindowActive(nowMs, serviceIdentity);

        int senderSuccessCount = trustPort.getSenderSuccessCount(safeSender);
        int senderRecentCount = senderAnalyzer.recentFrequency(
            safeSender, entropyAnalyzer.eventsView(nowMs, config), trustPort
        );
        boolean behavioralTrustPromotion = senderAnalyzer.isBehavioralTrustPromotion(
            senderSuccessCount, senderRecentCount, hasDomain, trustedByKnownService
        );

        DetectionContext ctx = new DetectionContext(
            safeSender, safeBody, cluster, messageHash, safeSimContext,
            serviceIdentity, otpGroupKey, campaignId, nowMs,
            globalCount60, globalCount120, clusterCount120,
            templateCount120, templateUniqueSenders,
            entropy.uniqueSenders, entropy.entropyBits, entropy.totalEvents, entropyRatio,
            reputationRisk, hasOtpToken, hasDomain, enterpriseSender,
            trustedByWhitelist, trustedByLearned, trustedByContact,
            trustedByKnownService, userRequestedOtp,
            senderSuccessCount, senderRecentCount, behavioralTrustPromotion
        );

        if (config.adaptiveEnabled && stateRepo != null && anomalyDetector.getBaseline(safeSimContext) == null) {
            try {
                anomalyDetector.restoreBaseline(safeSimContext, stateRepo.loadBaseline(safeSimContext), nowMs);
            } catch (RuntimeException ignored) {
                // Use the cold baseline if storage is unavailable.
            }
        }
        AnomalyDetector.AnomalyAssessment anomaly = anomalyDetector.evaluate(
            safeSimContext, globalCount60, nowMs,
            trustPort.isDeviceLocked(), hasOtpToken, config
        );
        int baseRiskScore = riskScorer.computeRiskScore(ctx, config);
        int riskScore = baseRiskScore + anomaly.adaptiveRiskPoints;
        int trustScore = trustScorer.computeTrustScore(ctx, config);
        ConfidenceScorer.ConfidenceResult confidence = confidenceScorer.evaluate(
            trustScore, baseRiskScore, anomaly.adaptiveRiskPoints
        );
        int confidenceScore = confidence.rawMargin;

        ShieldDecision.EscalationLevel rawEscalation = escalationPolicy.deriveEscalation(
            globalCount60, globalCount120, clusterCount120, riskScore, config
        );
        boolean campaignLockMode = campaignDetector.isCampaignLockActive(
            hasOtpToken, entropy.totalEvents, entropyRatio, config
        );
        ShieldDecision.EscalationLevel escalation = escalationPolicy.applyCooldownAndLockdown(
            rawEscalation, campaignLockMode, nowMs, trustPort, config
        );
        boolean panicMode = escalation == ShieldDecision.EscalationLevel.ATTACK
            || escalation == ShieldDecision.EscalationLevel.LOCKDOWN;

        ShieldDecision decision = decisionPolicy.decide(
            ctx, escalation, panicMode, campaignLockMode,
            riskScore, trustScore, confidenceScore,
            burstDetector, otpGroupManager, trustPort, config
        );

        CriticalMessageDetector.CriticalAssessment critical = criticalMessageDetector.analyze(safeBody);
        if (critical.critical && trustPort.isFraudAlertEnabled()) {
            String surfacedReason = critical.hasSuspiciousUrl
                ? "critical_suspicious_" + critical.reason
                : critical.reason;
            decision = new ShieldDecision(
                ShieldDecision.Action.ALLOW,
                surfacedReason,
                escalation,
                panicMode,
                cluster,
                messageHash,
                campaignId,
                config.configVersion,
                true,
                critical.category.name(),
                critical.reason,
                critical.hasSuspiciousUrl
            );
        }

        if (decision.action == ShieldDecision.Action.ALLOW && hasOtpToken && !decision.criticalAlert) {
            trustPolicy.recordSafeOtpOutcome(
                safeSender, nowMs, escalation, riskScore, campaignLockMode,
                trustedByWhitelist, trustedByLearned, trustedByContact,
                trustPort, config
            );
        } else {
            trustPolicy.revokeIfAbusive(
                safeSender, trustedByLearned, trustedByWhitelist, trustedByContact,
                decision.action, riskScore, config, trustPort
            );
        }

        reputationRepo.recordDecision(cluster, decision.action, nowMs);
        campaignRepo.recordCampaign(campaignId, messageHash, cluster, escalation, templateUniqueSenders, nowMs);
        boolean baselineChanged = anomalyDetector.recordOutcome(
            safeSimContext, globalCount60, nowMs, escalation, riskScore, campaignLockMode, config
        );
        if (stateRepo != null && baselineChanged) {
            try {
                stateRepo.saveBaseline(anomalyDetector.getBaseline(safeSimContext));
            } catch (RuntimeException ignored) {
                // Baseline persistence must not change the delivery decision.
            }
        }
        persistStateSafely(stateRepo, trustPort, nowMs);
        return decision;
    }

    public synchronized void hydrateIfNeeded(StateRepository stateRepo, TrustContextPort trustPort, long nowMs) {
        if (hydrated) {
            return;
        }
        hydrated = true;
        if (stateRepo == null) {
            return;
        }
        try {
            EngineStateSnapshot snapshot = stateRepo.loadState();
            if (snapshot == null || snapshot.schemaVersion <= 0) {
                return;
            }
            if (snapshot.lastUpdatedMs > 0L
                && (nowMs < snapshot.lastUpdatedMs - BACKWARD_CLOCK_JUMP_THRESHOLD_MS
                    || nowMs - snapshot.lastUpdatedMs > STALE_OFFLINE_GAP_MS)) {
                return;
            }

            lastEventTimestampMs = snapshot.lastUpdatedMs;
            escalationPolicy.restoreState(
                snapshot.escalation,
                snapshot.attackCooldownUntilMs,
                snapshot.recoveryUntilMs,
                trustPort.getLockdownUntilMs(),
                nowMs
            );

            for (EngineStateSnapshot.RecentEventRecord record : snapshot.recentEvents) {
                if (record == null || record.timestampMs > nowMs
                    || (nowMs - record.timestampMs) > config.window120sMs) {
                    continue;
                }
                burstDetector.record(record.cluster, record.timestampMs, config);
                templateAnalyzer.record(record.otpGroupKey, record.sender, record.timestampMs, config);
                entropyAnalyzer.record(record.sender, record.timestampMs, config);
                recordRecentEvent(record.sender, record.cluster, record.otpGroupKey, record.timestampMs);
            }
            otpGroupManager.restoreGroups(snapshot.otpGroups, nowMs, config);
        } catch (Throwable ignored) {
            // Corrupted or unavailable state must fail safely to clean NORMAL state.
            resetInMemoryStateOnly();
            hydrated = true;
        }
    }

    private void handleClockOrOfflineJump(long nowMs, TrustContextPort trustPort) {
        if (lastEventTimestampMs > 0L) {
            boolean backwardJump = nowMs < lastEventTimestampMs - BACKWARD_CLOCK_JUMP_THRESHOLD_MS;
            boolean staleGap = (nowMs - lastEventTimestampMs) > STALE_OFFLINE_GAP_MS;
            if (backwardJump || staleGap) {
                resetInMemoryStateOnly();
                trustPort.setLockdownUntilMs(0L);
            }
        }
        lastEventTimestampMs = nowMs;
    }

    private void recordRecentEvent(String sender, String cluster, String otpGroupKey, long nowMs) {
        while (!recentEvents.isEmpty() && (nowMs - recentEvents.peekFirst().timestampMs) > config.window120sMs) {
            recentEvents.removeFirst();
        }
        if (recentEvents.size() >= MAX_PERSISTED_RECENT_EVENTS) {
            recentEvents.removeFirst();
        }
        recentEvents.addLast(new EngineStateSnapshot.RecentEventRecord(sender, cluster, otpGroupKey, nowMs));
    }

    private void persistStateSafely(StateRepository stateRepo, TrustContextPort trustPort, long nowMs) {
        if (stateRepo == null) {
            return;
        }
        try {
            EngineStateSnapshot snapshot = new EngineStateSnapshot(
                EngineStateSnapshot.CURRENT_SCHEMA_VERSION,
                escalationPolicy.getCurrentEscalation(),
                escalationPolicy.getAttackCooldownUntilMs(),
                trustPort.getLockdownUntilMs(),
                escalationPolicy.getRecoveryUntilMs(),
                nowMs,
                new ArrayList<>(recentEvents),
                otpGroupManager.exportGroups(nowMs, config)
            );
            stateRepo.saveState(snapshot);
        } catch (Throwable ignored) {
        }
    }

    public ShieldDecision.EscalationLevel getCurrentEscalation() {
        return escalationPolicy.getCurrentEscalation();
    }

    public boolean isPanicModeActive() {
        return escalationPolicy.isPanicModeActive();
    }

    public synchronized void reset() {
        resetInMemoryStateOnly();
        hydrated = false;
        lastEventTimestampMs = 0L;
    }

    private void resetInMemoryStateOnly() {
        burstDetector.reset();
        entropyAnalyzer.reset();
        templateAnalyzer.reset();
        otpGroupManager.reset();
        escalationPolicy.reset();
        anomalyDetector.reset();
        recentEvents.clear();
    }
}
