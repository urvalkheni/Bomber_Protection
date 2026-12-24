package com.smsshield.core.state;

import com.smsshield.core.model.ShieldDecision;

import java.util.Collections;
import java.util.List;

/**
 * Versioned, privacy-preserving snapshot of {@code CoreShieldEngine} state.
 * Contains no raw SMS bodies or OTP values.
 */
public final class EngineStateSnapshot {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static final class RecentEventRecord {
        public final String sender;
        public final String cluster;
        public final String otpGroupKey;
        public final long timestampMs;

        public RecentEventRecord(String sender, String cluster, String otpGroupKey, long timestampMs) {
            this.sender = sender == null ? "" : sender;
            this.cluster = cluster == null ? "UNKNOWN" : cluster;
            this.otpGroupKey = otpGroupKey == null ? "" : otpGroupKey;
            this.timestampMs = timestampMs;
        }
    }

    public static final class OtpGroupRecord {
        public final String otpGroupKey;
        public final long lastSeenMs;
        public final int seenCount;
        public final int allowedCount;
        public final int overrideCount;
        public final int primaryScore;
        public final long primarySelectedAtMs;
        public final String primarySender;

        public OtpGroupRecord(String otpGroupKey, long lastSeenMs, int seenCount, int allowedCount,
                              int overrideCount, int primaryScore, long primarySelectedAtMs,
                              String primarySender) {
            this.otpGroupKey = otpGroupKey == null ? "" : otpGroupKey;
            this.lastSeenMs = lastSeenMs;
            this.seenCount = seenCount;
            this.allowedCount = allowedCount;
            this.overrideCount = overrideCount;
            this.primaryScore = primaryScore;
            this.primarySelectedAtMs = primarySelectedAtMs;
            this.primarySender = primarySender == null ? "" : primarySender;
        }
    }

    public final int schemaVersion;
    public final ShieldDecision.EscalationLevel escalation;
    public final long attackCooldownUntilMs;
    public final long lockdownUntilMs;
    public final long recoveryUntilMs;
    public final long lastUpdatedMs;
    public final List<RecentEventRecord> recentEvents;
    public final List<OtpGroupRecord> otpGroups;

    public EngineStateSnapshot(int schemaVersion,
                               ShieldDecision.EscalationLevel escalation,
                               long attackCooldownUntilMs,
                               long lockdownUntilMs,
                               long recoveryUntilMs,
                               long lastUpdatedMs,
                               List<RecentEventRecord> recentEvents,
                               List<OtpGroupRecord> otpGroups) {
        this.schemaVersion = schemaVersion;
        this.escalation = escalation == null ? ShieldDecision.EscalationLevel.NORMAL : escalation;
        this.attackCooldownUntilMs = attackCooldownUntilMs;
        this.lockdownUntilMs = lockdownUntilMs;
        this.recoveryUntilMs = recoveryUntilMs;
        this.lastUpdatedMs = lastUpdatedMs;
        this.recentEvents = recentEvents == null ? Collections.emptyList() : recentEvents;
        this.otpGroups = otpGroups == null ? Collections.emptyList() : otpGroups;
    }
}
