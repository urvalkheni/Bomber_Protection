package com.smsshield.core.model;

/**
 * Platform-independent evaluation decision produced by {@code CoreShieldEngine}.
 */
public final class ShieldDecision {
    public enum EscalationLevel {
        NORMAL,
        SUSPICIOUS,
        ATTACK,
        LOCKDOWN,
        RECOVERY
    }

    public enum Action {
        ALLOW,
        BLOCKED,
        SILENCED,
        QUARANTINED
    }

    public final Action action;
    public final String reason;
    public final EscalationLevel escalation;
    public final boolean panicMode;
    public final String cluster;
    public final String messageHash;
    public final String campaignId;
    public final String configVersion;
    public final boolean criticalAlert;
    public final String criticalCategory;
    public final String criticalReason;
    public final boolean criticalSuspiciousUrl;

    public ShieldDecision(Action action, String reason, EscalationLevel escalation,
                          boolean panicMode, String cluster, String messageHash,
                          String campaignId, String configVersion) {
        this(action, reason, escalation, panicMode, cluster, messageHash, campaignId, configVersion,
            false, "NONE", "", false);
    }

    public ShieldDecision(Action action, String reason, EscalationLevel escalation,
                          boolean panicMode, String cluster, String messageHash,
                          String campaignId, String configVersion,
                          boolean criticalAlert, String criticalCategory,
                          String criticalReason, boolean criticalSuspiciousUrl) {
        this.action = action;
        this.reason = reason;
        this.escalation = escalation;
        this.panicMode = panicMode;
        this.cluster = cluster;
        this.messageHash = messageHash;
        this.campaignId = campaignId;
        this.configVersion = configVersion;
        this.criticalAlert = criticalAlert;
        this.criticalCategory = criticalCategory == null ? "NONE" : criticalCategory;
        this.criticalReason = criticalReason == null ? "" : criticalReason;
        this.criticalSuspiciousUrl = criticalSuspiciousUrl;
    }

    public boolean shouldSuppressDelivery() {
        return action != Action.ALLOW;
    }

    public static ShieldDecision allow(EscalationLevel escalation, boolean panicMode,
                                       String cluster, String messageHash,
                                       String campaignId, String configVersion) {
        return new ShieldDecision(Action.ALLOW, "allowed", escalation, panicMode, cluster, messageHash, campaignId, configVersion);
    }

    public static ShieldDecision allowed(String reason, EscalationLevel escalation, boolean panicMode,
                                         String cluster, String messageHash,
                                         String campaignId, String configVersion) {
        return new ShieldDecision(Action.ALLOW, reason, escalation, panicMode, cluster, messageHash, campaignId, configVersion);
    }

    public static ShieldDecision blocked(String reason, EscalationLevel escalation, boolean panicMode,
                                         String cluster, String messageHash,
                                         String campaignId, String configVersion) {
        return new ShieldDecision(Action.BLOCKED, reason, escalation, panicMode, cluster, messageHash, campaignId, configVersion);
    }

    public static ShieldDecision silenced(String reason, EscalationLevel escalation, boolean panicMode,
                                          String cluster, String messageHash,
                                          String campaignId, String configVersion) {
        return new ShieldDecision(Action.SILENCED, reason, escalation, panicMode, cluster, messageHash, campaignId, configVersion);
    }

    public static ShieldDecision quarantined(String reason, EscalationLevel escalation, boolean panicMode,
                                             String cluster, String messageHash,
                                             String campaignId, String configVersion) {
        return new ShieldDecision(Action.QUARANTINED, reason, escalation, panicMode, cluster, messageHash, campaignId, configVersion);
    }
}
