package com.smsshield.core.model;

/**
 * Structured, privacy-preserving evidence explaining why a {@link ShieldDecision} was made.
 */
public final class DetectionEvidence {
    public final int riskScore;
    public final int trustScore;
    public final int confidenceScore;
    public final int globalCount60;
    public final int globalCount120;
    public final int globalCount300;
    public final int nearTemplateCount;
    public final double burstAcceleration;
    public final long minInterarrivalMs;
    public final String normalizedServiceId;

    public DetectionEvidence(int riskScore, int trustScore, int confidenceScore,
                             int globalCount60, int globalCount120, int globalCount300,
                             int nearTemplateCount, double burstAcceleration,
                             long minInterarrivalMs, String normalizedServiceId) {
        this.riskScore = riskScore;
        this.trustScore = trustScore;
        this.confidenceScore = confidenceScore;
        this.globalCount60 = globalCount60;
        this.globalCount120 = globalCount120;
        this.globalCount300 = globalCount300;
        this.nearTemplateCount = nearTemplateCount;
        this.burstAcceleration = burstAcceleration;
        this.minInterarrivalMs = minInterarrivalMs;
        this.normalizedServiceId = normalizedServiceId == null ? "" : normalizedServiceId;
    }
}
