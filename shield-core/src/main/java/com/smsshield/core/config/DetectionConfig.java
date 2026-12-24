package com.smsshield.core.config;

/**
 * Immutable threshold and window configuration for {@code shield-core}.
 * Preserves the exact V2 baseline defaults from {@code ShieldEngine}.
 */
public final class DetectionConfig {
    public static final String DEFAULT_CONFIG_VERSION = "v4-adaptive-1";

    public final String configVersion;
    public final boolean adaptiveEnabled;
    public final long window60sMs;
    public final long window120sMs;
    public final long window300sMs;
    public final long otpSelectionWindowMs;
    public final long protectedLateOverrideWindowMs;
    public final long recoveryWindowMs;
    public final double nearTemplateJaccardThreshold;

    public final int suspiciousLimit60s;
    public final int attackLimit120s;
    public final int lockdownLimit120s;

    public final int clusterSuspicious60s;
    public final int clusterAttack120s;
    public final int clusterLockdown120s;

    public final int suspiciousScore;
    public final int attackScore;
    public final int lockdownScore;

    public final int primaryOtpUpgradeMargin;
    public final int autoTrustAfterSuccessCount;
    public final long minAutoTrustSpacingMs;
    public final int maxOtpOverrideAllowancesPerGroup;
    public final int highConfidencePriorityScore;

    public final int campaignLockMinEvents;
    public final double campaignLockEntropyRatio;

    private DetectionConfig(String configVersion, boolean adaptiveEnabled) {
        this.configVersion = configVersion;
        this.adaptiveEnabled = adaptiveEnabled;
        this.window60sMs = 60_000L;
        this.window120sMs = 120_000L;
        this.window300sMs = 300_000L;
        this.otpSelectionWindowMs = 120_000L;
        this.protectedLateOverrideWindowMs = 60_000L;
        this.recoveryWindowMs = 120_000L;
        this.nearTemplateJaccardThreshold = 0.75d;

        this.suspiciousLimit60s = 6;
        this.attackLimit120s = 10;
        this.lockdownLimit120s = 15;

        this.clusterSuspicious60s = 4;
        this.clusterAttack120s = 7;
        this.clusterLockdown120s = 10;

        this.suspiciousScore = 4;
        this.attackScore = 7;
        this.lockdownScore = 10;

        this.primaryOtpUpgradeMargin = 15;
        this.autoTrustAfterSuccessCount = 5;
        this.minAutoTrustSpacingMs = 300_000L;
        this.maxOtpOverrideAllowancesPerGroup = 1;
        this.highConfidencePriorityScore = 70;

        this.campaignLockMinEvents = 7;
        this.campaignLockEntropyRatio = 0.70d;
    }

    public static DetectionConfig defaults() {
        return new DetectionConfig(DEFAULT_CONFIG_VERSION, true);
    }

    public static DetectionConfig staticBaseline() {
        return new DetectionConfig("v3-static-fallback", false);
    }
}
