package com.smsshield.core.scoring;

/**
 * Computes bounded, explainable detection confidence (0..100) from risk, trust, and anomaly signals.
 */
public final class ConfidenceScorer {
    public enum ConfidenceBand {
        LOW,
        MEDIUM,
        HIGH
    }

    public static final class ConfidenceResult {
        public final int rawMargin;
        public final int calibratedPercent;
        public final ConfidenceBand band;

        public ConfidenceResult(int rawMargin, int calibratedPercent, ConfidenceBand band) {
            this.rawMargin = rawMargin;
            this.calibratedPercent = calibratedPercent;
            this.band = band;
        }
    }

    public ConfidenceResult evaluate(int trustScore, int riskScore, int adaptivePoints) {
        int effectiveRisk = riskScore + adaptivePoints;
        int rawMargin = trustScore - (effectiveRisk * 10);
        int magnitude = Math.min(100, Math.abs(rawMargin));
        int calibrated = Math.max(10, Math.min(99, 50 + (magnitude / 2)));
        ConfidenceBand band = calibrated >= 80
            ? ConfidenceBand.HIGH
            : (calibrated >= 65 ? ConfidenceBand.MEDIUM : ConfidenceBand.LOW);
        return new ConfidenceResult(rawMargin, calibrated, band);
    }
}
