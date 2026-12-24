package com.smsshield.core.engine;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.BurstDetector;
import com.smsshield.core.detection.CampaignDetector;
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
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;
import com.smsshield.core.scoring.RiskScorer;
import com.smsshield.core.scoring.TrustScorer;

/**
 * Platform-independent orchestrator for {@code shield-core}.
 * Contains zero Android framework dependencies.
 */
public final class CoreShieldEngine {
    private final DetectionConfig config;
    private final BurstDetector burstDetector = new BurstDetector();
    private final EntropyAnalyzer entropyAnalyzer = new EntropyAnalyzer();
    private final SenderAnalyzer senderAnalyzer = new SenderAnalyzer();
    private final TemplateAnalyzer templateAnalyzer = new TemplateAnalyzer();
    private final CampaignDetector campaignDetector = new CampaignDetector();
    private final OtpGroupManager otpGroupManager = new OtpGroupManager();
    private final RiskScorer riskScorer = new RiskScorer();
    private final TrustScorer trustScorer = new TrustScorer();
    private final EscalationPolicy escalationPolicy = new EscalationPolicy();
    private final DecisionPolicy decisionPolicy = new DecisionPolicy();

    public CoreShieldEngine(DetectionConfig config) {
        this.config = config == null ? DetectionConfig.defaults() : config;
    }

    public synchronized ShieldDecision evaluate(SmsEvent event, TrustContextPort trustPort,
                                                 ReputationRepository reputationRepo,
                                                 CampaignRepository campaignRepo) {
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
        long nowMs = event.timestampMs;

        String cluster = SenderNormalizer.clusterKey(safeSender);
        String messageHash = TemplateHasher.messageHash(safeBody);
        String safeSimContext = TemplateHasher.sanitizeSimContext(event.simContext);
        String serviceIdentity = SenderNormalizer.resolveServiceIdentity(safeBody, safeSender, cluster);
        String otpGroupKey = TemplateHasher.buildOtpGroupKey(messageHash, serviceIdentity, safeSimContext);
        String campaignId = TemplateHasher.buildCampaignId(
            messageHash, serviceIdentity, safeSimContext, nowMs, config.window120sMs
        );

        burstDetector.record(cluster, nowMs, config);
        templateAnalyzer.record(otpGroupKey, safeSender, nowMs, config);
        entropyAnalyzer.record(safeSender, nowMs, config);

        int globalCount60 = burstDetector.globalCount60();
        int globalCount120 = burstDetector.globalCount120();
        int clusterCount120 = burstDetector.clusterCount120(cluster);
        int templateCount120 = templateAnalyzer.templateCount120(otpGroupKey);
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

        int riskScore = riskScorer.computeRiskScore(ctx, config);
        int trustScore = trustScorer.computeTrustScore(ctx, config);
        int confidenceScore = trustScore - (riskScore * 10);

        ShieldDecision.EscalationLevel rawEscalation = escalationPolicy.deriveEscalation(
            globalCount60, globalCount120, clusterCount120, riskScore, config
        );
        boolean campaignLockMode = campaignDetector.isCampaignLockActive(
            hasOtpToken, entropy.totalEvents, entropyRatio, config
        );
        ShieldDecision.EscalationLevel escalation = escalationPolicy.applyCooldownAndLockdown(
            rawEscalation, campaignLockMode, nowMs, trustPort
        );
        boolean panicMode = escalation == ShieldDecision.EscalationLevel.ATTACK
            || escalation == ShieldDecision.EscalationLevel.LOCKDOWN;

        ShieldDecision decision = decisionPolicy.decide(
            ctx, escalation, panicMode, campaignLockMode,
            riskScore, trustScore, confidenceScore,
            burstDetector, otpGroupManager, trustPort, config
        );

        if (decision.action == ShieldDecision.Action.ALLOW && hasOtpToken
            && !trustedByWhitelist && !trustedByLearned && !trustedByContact) {
            int successCount = trustPort.incrementSenderSuccessCount(safeSender);
            if (successCount >= config.autoTrustAfterSuccessCount) {
                trustPort.addLearnedTrustedSender(safeSender);
                trustPort.clearSenderSuccessCount(safeSender);
            }
        }

        reputationRepo.recordDecision(cluster, decision.action, nowMs);
        campaignRepo.recordCampaign(campaignId, messageHash, cluster, escalation, templateUniqueSenders, nowMs);
        return decision;
    }

    public ShieldDecision.EscalationLevel getCurrentEscalation() {
        return escalationPolicy.getCurrentEscalation();
    }

    public boolean isPanicModeActive() {
        return escalationPolicy.isPanicModeActive();
    }

    public synchronized void reset() {
        burstDetector.reset();
        entropyAnalyzer.reset();
        templateAnalyzer.reset();
        otpGroupManager.reset();
        escalationPolicy.reset();
    }
}
