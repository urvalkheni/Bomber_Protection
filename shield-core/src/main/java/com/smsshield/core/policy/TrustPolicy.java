package com.smsshield.core.policy;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.ports.TrustContextPort;

/**
 * Manages explicit trust tiers, anti-poisoning promotion rules, and revocation.
 */
public final class TrustPolicy {
    public enum TrustTier {
        MANUAL_WHITELIST,
        CONTACT,
        LEARNED_TRUST,
        TEMPORARY_INTENT,
        KNOWN_SERVICE_HEURISTIC,
        UNTRUSTED
    }

    public TrustTier resolveTier(boolean whitelisted, boolean contact, boolean learned,
                                 boolean userRequestedOtp, boolean knownService) {
        if (whitelisted) return TrustTier.MANUAL_WHITELIST;
        if (contact) return TrustTier.CONTACT;
        if (learned) return TrustTier.LEARNED_TRUST;
        if (userRequestedOtp) return TrustTier.TEMPORARY_INTENT;
        if (knownService) return TrustTier.KNOWN_SERVICE_HEURISTIC;
        return TrustTier.UNTRUSTED;
    }

    /**
     * Prevents trust poisoning by requiring calm escalation, low risk,
     * and minimum time spacing between consecutive safe OTP deliveries.
     */
    public void recordSafeOtpOutcome(String sender, long nowMs,
                                   ShieldDecision.EscalationLevel escalation,
                                   int riskScore, boolean campaignLockMode,
                                   boolean trustedByWhitelist, boolean trustedByLearned,
                                   boolean trustedByContact, TrustContextPort trustPort,
                                   DetectionConfig config) {
        if (trustedByWhitelist || trustedByLearned || trustedByContact) {
            return;
        }
        if (campaignLockMode
            || escalation == ShieldDecision.EscalationLevel.ATTACK
            || escalation == ShieldDecision.EscalationLevel.LOCKDOWN
            || escalation == ShieldDecision.EscalationLevel.RECOVERY
            || riskScore >= config.suspiciousScore) {
            return;
        }

        long lastSuccessMs = trustPort.getSenderLastSuccessMs(sender);
        if (lastSuccessMs > 0L && (nowMs - lastSuccessMs) < config.minAutoTrustSpacingMs) {
            return;
        }

        trustPort.setSenderLastSuccessMs(sender, nowMs);
        int successCount = trustPort.incrementSenderSuccessCount(sender);
        if (successCount >= config.autoTrustAfterSuccessCount) {
            trustPort.addLearnedTrustedSender(sender);
            trustPort.clearSenderSuccessCount(sender);
        }
    }

    /**
     * Revokes learned trust if a previously auto-trusted sender participates in an attack.
     */
    public void revokeIfAbusive(String sender, boolean trustedByLearned,
                                boolean trustedByWhitelist, boolean trustedByContact,
                                ShieldDecision.Action action, int riskScore,
                                DetectionConfig config, TrustContextPort trustPort) {
        if (!trustedByLearned || trustedByWhitelist || trustedByContact) {
            return;
        }
        if (action != ShieldDecision.Action.ALLOW && riskScore >= config.attackScore) {
            trustPort.revokeLearnedTrustedSender(sender);
        }
    }
}
