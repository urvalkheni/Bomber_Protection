package com.smsshield.core.policy;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.ports.TrustContextPort;

/**
 * Computes escalation transitions and manages attack cooldown & lockdown windows.
 */
public final class EscalationPolicy {
    private volatile ShieldDecision.EscalationLevel currentEscalation = ShieldDecision.EscalationLevel.NORMAL;
    private volatile long attackCooldownUntilMs = 0L;

    public ShieldDecision.EscalationLevel deriveEscalation(int count60, int count120,
                                                           int clusterCount120, int riskScore,
                                                           DetectionConfig config) {
        if (count120 >= config.lockdownLimit120s
            || clusterCount120 >= config.clusterLockdown120s
            || riskScore >= config.lockdownScore) {
            return ShieldDecision.EscalationLevel.LOCKDOWN;
        }
        if (count120 >= config.attackLimit120s
            || clusterCount120 >= config.clusterAttack120s
            || riskScore >= config.attackScore) {
            return ShieldDecision.EscalationLevel.ATTACK;
        }
        if (count60 >= config.suspiciousLimit60s || riskScore >= config.suspiciousScore) {
            return ShieldDecision.EscalationLevel.SUSPICIOUS;
        }
        return ShieldDecision.EscalationLevel.NORMAL;
    }

    public ShieldDecision.EscalationLevel applyCooldownAndLockdown(
        ShieldDecision.EscalationLevel escalation,
        boolean campaignLockMode,
        long nowMs,
        TrustContextPort trustPort
    ) {
        ShieldDecision.EscalationLevel next = applyAttackCooldown(escalation, nowMs, trustPort);
        currentEscalation = next;

        if (next == ShieldDecision.EscalationLevel.LOCKDOWN) {
            long untilMs = nowMs + trustPort.getLockdownMinutes() * 60_000L;
            trustPort.setLockdownUntilMs(untilMs);
        }

        if (nowMs < trustPort.getLockdownUntilMs() && next != ShieldDecision.EscalationLevel.LOCKDOWN) {
            next = ShieldDecision.EscalationLevel.LOCKDOWN;
            currentEscalation = next;
        }

        if (campaignLockMode) {
            next = maxEscalation(next, ShieldDecision.EscalationLevel.ATTACK);
            currentEscalation = next;
            attackCooldownUntilMs = Math.max(
                attackCooldownUntilMs,
                nowMs + trustPort.getAttackCooldownMs()
            );
        }
        return next;
    }

    private ShieldDecision.EscalationLevel applyAttackCooldown(ShieldDecision.EscalationLevel escalation,
                                                               long nowMs,
                                                               TrustContextPort trustPort) {
        if (escalation == ShieldDecision.EscalationLevel.ATTACK
            || escalation == ShieldDecision.EscalationLevel.LOCKDOWN) {
            long untilMs = nowMs + trustPort.getAttackCooldownMs();
            attackCooldownUntilMs = Math.max(attackCooldownUntilMs, untilMs);
            return escalation;
        }
        if (nowMs < attackCooldownUntilMs
            && escalation.ordinal() < ShieldDecision.EscalationLevel.ATTACK.ordinal()) {
            return ShieldDecision.EscalationLevel.ATTACK;
        }
        return escalation;
    }

    public static ShieldDecision.EscalationLevel maxEscalation(ShieldDecision.EscalationLevel left,
                                                               ShieldDecision.EscalationLevel right) {
        return left.ordinal() >= right.ordinal() ? left : right;
    }

    public ShieldDecision.EscalationLevel getCurrentEscalation() {
        return currentEscalation;
    }

    public boolean isPanicModeActive() {
        return currentEscalation == ShieldDecision.EscalationLevel.ATTACK
            || currentEscalation == ShieldDecision.EscalationLevel.LOCKDOWN;
    }

    public void reset() {
        currentEscalation = ShieldDecision.EscalationLevel.NORMAL;
        attackCooldownUntilMs = 0L;
    }
}
