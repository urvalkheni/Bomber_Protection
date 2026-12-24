package com.smsshield.core.otp;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.DetectionContext;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.ports.TrustContextPort;

/**
 * Selects the safest primary OTP within a campaign group and handles non-destructive late overrides.
 */
public final class PrimaryOtpSelector {
    public ShieldDecision evaluate(DetectionContext ctx, ShieldDecision.EscalationLevel escalation,
                                   boolean panicMode, int riskScore, int trustScore,
                                   int confidenceScore, boolean campaignLockMode,
                                   OtpGroupManager groupManager, TrustContextPort trustPort,
                                   DetectionConfig config) {
        OtpGroupManager.OtpGroupState group = groupManager.getOrCreateGroup(ctx.otpGroupKey, ctx.nowMs, config);
        int priorityScore = computeOtpPriorityScore(
            ctx.trustedSender,
            ctx.trustedByKnownService,
            ctx.hasDomain,
            group.seenCount,
            ctx.templateCount120,
            ctx.entropyRatio,
            riskScore,
            trustScore,
            confidenceScore,
            config
        );
        boolean highConfidenceOtp = isHighConfidenceOtp(priorityScore, trustScore, riskScore, confidenceScore, config);

        int intentMax = trustPort.getExpectOtpMaxMessages();
        int usedIntentAllowance = groupManager.usedIntentAllowance(ctx.serviceIdentity, ctx.nowMs, config);
        if (ctx.userRequestedOtp && usedIntentAllowance >= intentMax) {
            return ShieldDecision.quarantined(
                "otp_intent_window_limit_" + ctx.serviceIdentity,
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        int usedCampaignAllowance = groupManager.usedCampaignAllowance(ctx.nowMs, config);

        boolean explicitTrustOrIntent = ctx.trustedByWhitelist || ctx.trustedByContact || ctx.userRequestedOtp;
        if (group.allowedCount == 0) {
            if (campaignLockMode && usedCampaignAllowance >= 1 && !highConfidenceOtp && !explicitTrustOrIntent) {
                return ShieldDecision.quarantined(
                    "campaign_lock_global_otp_limit",
                    escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
                );
            }
            if (!ctx.trustedSender && !ctx.userRequestedOtp && riskScore >= config.lockdownScore + 1 && !highConfidenceOtp) {
                return ShieldDecision.quarantined(
                    "otp_primary_high_risk",
                    escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
                );
            }

            group.allowedCount = 1;
            group.primaryScore = priorityScore;
            group.primarySelectedAtMs = ctx.nowMs;
            group.primarySender = ctx.sender;
            groupManager.registerAllowedOtp(ctx.userRequestedOtp, campaignLockMode, ctx.serviceIdentity, ctx.nowMs, config);
            return ShieldDecision.allowed(
                "otp_primary_selected",
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        boolean sameSenderAsPrimary = trustPort.sendersMatch(ctx.sender, group.primarySender);
        boolean betterCandidate = priorityScore >= group.primaryScore + config.primaryOtpUpgradeMargin;
        boolean withinProtectedLateWindow = group.primarySelectedAtMs > 0L
            && (ctx.nowMs - group.primarySelectedAtMs) <= config.protectedLateOverrideWindowMs;
        boolean protectedLateOverride = betterCandidate && highConfidenceOtp && withinProtectedLateWindow;

        if (campaignLockMode && usedCampaignAllowance >= 1 && !protectedLateOverride) {
            return ShieldDecision.quarantined(
                "campaign_lock_global_otp_limit",
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        if (protectedLateOverride && group.overrideCount < config.maxOtpOverrideAllowancesPerGroup) {
            group.overrideCount += 1;
            group.allowedCount += 1;
            group.primaryScore = priorityScore;
            group.primarySelectedAtMs = ctx.nowMs;
            group.primarySender = ctx.sender;
            groupManager.registerAllowedOtp(ctx.userRequestedOtp, false, ctx.serviceIdentity, ctx.nowMs, config);
            return ShieldDecision.allowed(
                "otp_primary_override_protected",
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        if (betterCandidate && group.overrideCount < config.maxOtpOverrideAllowancesPerGroup) {
            group.overrideCount += 1;
            group.allowedCount += 1;
            group.primaryScore = priorityScore;
            group.primarySelectedAtMs = ctx.nowMs;
            group.primarySender = ctx.sender;
            groupManager.registerAllowedOtp(ctx.userRequestedOtp, false, ctx.serviceIdentity, ctx.nowMs, config);
            return ShieldDecision.allowed(
                "otp_primary_override_late",
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        if (ctx.userRequestedOtp && group.allowedCount < intentMax && (sameSenderAsPrimary || betterCandidate)) {
            group.allowedCount += 1;
            if (betterCandidate) {
                group.primaryScore = priorityScore;
                group.primarySelectedAtMs = ctx.nowMs;
                group.primarySender = ctx.sender;
            }
            groupManager.registerAllowedOtp(true, false, ctx.serviceIdentity, ctx.nowMs, config);
            return ShieldDecision.allowed(
                sameSenderAsPrimary ? "otp_resend_same_sender" : "otp_primary_upgrade",
                escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
            );
        }

        return ShieldDecision.quarantined(
            "otp_non_primary_quarantine",
            escalation, panicMode, ctx.cluster, ctx.messageHash, ctx.campaignId, config.configVersion
        );
    }

    private static int computeOtpPriorityScore(boolean trustedSender, boolean trustedByKnownService,
                                               boolean hasDomain, int seenInGroup,
                                               int templateCount120, double entropyRatio,
                                               int riskScore, int trustScore, int confidenceScore,
                                               DetectionConfig config) {
        int score = 0;
        if (trustedSender) score += 40;
        if (trustedByKnownService) score += 30;
        if (hasDomain) score += 30;
        if (seenInGroup == 1) score += 4;
        if (entropyRatio > 0.70d) score -= 30;
        if (templateCount120 >= 5) score -= 25;
        else if (templateCount120 >= 3) score -= 12;
        if (riskScore >= config.attackScore) score -= 20;
        score += trustScore / 6;
        score += confidenceScore / 12;
        return score;
    }

    private static boolean isHighConfidenceOtp(int priorityScore, int trustScore,
                                               int riskScore, int confidenceScore,
                                               DetectionConfig config) {
        return priorityScore >= config.highConfidencePriorityScore
            || (trustScore >= 55 && riskScore <= config.attackScore)
            || confidenceScore >= 35;
    }
}
