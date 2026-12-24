package com.smsshield.core.policy;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.ports.TrustContextPort;

/**
 * Computes escalation transitions with hysteresis and a bounded {@code RECOVERY} state.
 */
public final class EscalationPolicy {
    private volatile ShieldDecision.EscalationLevel currentEscalation = ShieldDecision.EscalationLevel.NORMAL;
    private volatile long attackCooldownUntilMs = 0L;
    private volatile long recoveryUntilMs = 0L;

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
        ShieldDecision.EscalationLevel rawEscalation,
        boolean campaignLockMode,
        long nowMs,
        TrustContextPort trustPort,
        DetectionConfig config
    ) {
        ShieldDecision.EscalationLevel previous = currentEscalation;
        ShieldDecision.EscalationLevel next = rawEscalation;

        if (campaignLockMode) {
            next = maxEscalation(next, ShieldDecision.EscalationLevel.ATTACK);
        }

        if (next == ShieldDecision.EscalationLevel.LOCKDOWN) {
            long untilMs = nowMs + trustPort.getLockdownMinutes() * 60_000L;
            trustPort.setLockdownUntilMs(untilMs);
            attackCooldownUntilMs = Math.max(attackCooldownUntilMs, nowMs + trustPort.getAttackCooldownMs());
            recoveryUntilMs = Math.max(recoveryUntilMs, Math.max(untilMs, attackCooldownUntilMs) + config.recoveryWindowMs);
            currentEscalation = next;
            return next;
        }

        if (nowMs < trustPort.getLockdownUntilMs()) {
            next = ShieldDecision.EscalationLevel.LOCKDOWN;
            recoveryUntilMs = Math.max(recoveryUntilMs, trustPort.getLockdownUntilMs() + config.recoveryWindowMs);
            currentEscalation = next;
            return next;
        }

        if (next == ShieldDecision.EscalationLevel.ATTACK) {
            attackCooldownUntilMs = Math.max(attackCooldownUntilMs, nowMs + trustPort.getAttackCooldownMs());
            recoveryUntilMs = Math.max(recoveryUntilMs, attackCooldownUntilMs + config.recoveryWindowMs);
            currentEscalation = next;
            return next;
        }

        if (nowMs < attackCooldownUntilMs) {
            next = ShieldDecision.EscalationLevel.ATTACK;
            currentEscalation = next;
            return next;
        }

        boolean wasElevated = previous == ShieldDecision.EscalationLevel.ATTACK
            || previous == ShieldDecision.EscalationLevel.LOCKDOWN
            || previous == ShieldDecision.EscalationLevel.RECOVERY;
        if (wasElevated && nowMs < recoveryUntilMs) {
            next = ShieldDecision.EscalationLevel.RECOVERY;
            currentEscalation = next;
            return next;
        }

        currentEscalation = next;
        return next;
    }

    public void restoreState(ShieldDecision.EscalationLevel savedEscalation,
                             long savedAttackCooldownUntilMs,
                             long savedRecoveryUntilMs,
                             long lockdownUntilMs,
                             long nowMs) {
        this.attackCooldownUntilMs = savedAttackCooldownUntilMs > nowMs ? savedAttackCooldownUntilMs : 0L;
        this.recoveryUntilMs = savedRecoveryUntilMs > nowMs ? savedRecoveryUntilMs : 0L;

        if (nowMs < lockdownUntilMs) {
            this.currentEscalation = ShieldDecision.EscalationLevel.LOCKDOWN;
        } else if (nowMs < this.attackCooldownUntilMs) {
            this.currentEscalation = ShieldDecision.EscalationLevel.ATTACK;
        } else if (nowMs < this.recoveryUntilMs
            && (savedEscalation == ShieldDecision.EscalationLevel.ATTACK
                || savedEscalation == ShieldDecision.EscalationLevel.LOCKDOWN
                || savedEscalation == ShieldDecision.EscalationLevel.RECOVERY)) {
            this.currentEscalation = ShieldDecision.EscalationLevel.RECOVERY;
        } else {
            this.currentEscalation = ShieldDecision.EscalationLevel.NORMAL;
        }
    }

    public long getAttackCooldownUntilMs() {
        return attackCooldownUntilMs;
    }

    public long getRecoveryUntilMs() {
        return recoveryUntilMs;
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
        recoveryUntilMs = 0L;
    }
}
