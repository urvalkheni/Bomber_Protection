package com.smsshield.core.policy;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.BurstDetector;
import com.smsshield.core.model.DetectionContext;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.otp.OtpGroupManager;
import com.smsshield.core.otp.PrimaryOtpSelector;
import com.smsshield.core.ports.TrustContextPort;

/**
 * Combines detection context, scores, escalation state, and user policies into a {@link ShieldDecision}.
 */
public final class DecisionPolicy {
    private final PrimaryOtpSelector primaryOtpSelector = new PrimaryOtpSelector();

    public ShieldDecision decide(DetectionContext ctx, ShieldDecision.EscalationLevel escalation,
                                 boolean panicMode, boolean campaignLockMode,
                                 int riskScore, int trustScore, int confidenceScore,
                                 BurstDetector burstDetector, OtpGroupManager otpGroupManager,
                                 TrustContextPort trustPort, DetectionConfig config) {
        boolean strictPolicy = trustPort.isStrictPolicy();
        ShieldDecision decision;

        if (trustPort.isContactsOnly() && !ctx.trustedSender && !ctx.userRequestedOtp) {
            decision = strictPolicy
                ? ShieldDecision.quarantined("contacts_only_policy", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion)
                : ShieldDecision.silenced("contacts_only_policy", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (ctx.hasOtpToken) {
            decision = primaryOtpSelector.evaluate(
                ctx, escalation, panicMode, riskScore, trustScore, confidenceScore,
                campaignLockMode, otpGroupManager, trustPort, config
            );
        } else if (ctx.trustedSender) {
            decision = ShieldDecision.allowed("trusted_sender", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (ctx.reputationRisk >= 3) {
            decision = ShieldDecision.quarantined("bad_cluster_reputation", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (!burstDetector.consumeUnknownToken(ctx.sender, ctx.nowMs)) {
            decision = ShieldDecision.quarantined("unknown_sender_rate_limit", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (escalation == ShieldDecision.EscalationLevel.LOCKDOWN
            || riskScore >= config.lockdownScore + 1
            || confidenceScore <= -55) {
            decision = ShieldDecision.quarantined("extreme_flood_quarantine", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (riskScore >= config.attackScore
            || ctx.clusterCount120 >= config.clusterAttack120s
            || ctx.templateCount120 >= 5
            || (ctx.totalEntropyEvents > 5 && ctx.entropyRatio > 0.70d)) {
            decision = ShieldDecision.quarantined("high_risk_quarantine", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else if (riskScore >= config.suspiciousScore
            || escalation == ShieldDecision.EscalationLevel.SUSPICIOUS
            || confidenceScore < 0) {
            decision = strictPolicy
                ? ShieldDecision.quarantined("suspicious_quarantine", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion)
                : ShieldDecision.silenced("suspicious_silence", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        } else {
            decision = ShieldDecision.allow(escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        }

        if (trustPort.isMiuiHyperOsDevice() && decision.action == ShieldDecision.Action.BLOCKED) {
            decision = ShieldDecision.quarantined("miui_pipeline_resilience", escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion);
        }

        return decision;
    }
}
