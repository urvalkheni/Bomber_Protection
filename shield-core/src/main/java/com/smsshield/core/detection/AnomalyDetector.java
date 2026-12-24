package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.ShieldDecision;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Explainable, bounded adaptive baseline detector using EMA + MAD over calm traffic.
 * Attack traffic never updates learned baselines (prevents baseline poisoning).
 */
public final class AnomalyDetector {
    private static final int MAX_SAMPLES_PER_SIM = 30;
    private static final int MIN_SAMPLES_FOR_ADAPTATION = 10;
    private static final double EMA_ALPHA = 0.15d;
    private static final double DEFAULT_COLD_START_EMA = 2.0d;
    private static final long POST_ATTACK_SENSITIVITY_MS = 15L * 60_000L;

    public static final class SimBaseline {
        public final String simContext;
        public int sampleCount;
        public double emaRatePerMin = DEFAULT_COLD_START_EMA;
        public double madRatePerMin = 0.5d;
        public final Deque<Double> recentCalmRates = new ArrayDeque<>();
        public long lastCalmTimestampMs = 0L;

        public SimBaseline(String simContext) {
            this.simContext = simContext;
        }
    }

    public static final class AnomalyAssessment {
        public final int adaptiveRiskPoints;
        public final double emaRatePerMin;
        public final double madRatePerMin;
        public final boolean postAttackElevated;

        public AnomalyAssessment(int adaptiveRiskPoints, double emaRatePerMin,
                                 double madRatePerMin, boolean postAttackElevated) {
            this.adaptiveRiskPoints = adaptiveRiskPoints;
            this.emaRatePerMin = emaRatePerMin;
            this.madRatePerMin = madRatePerMin;
            this.postAttackElevated = postAttackElevated;
        }
    }

    private final Map<String, SimBaseline> baselinesBySim = new HashMap<>();
    private long postAttackElevatedUntilMs = 0L;

    public AnomalyAssessment evaluate(String simContext, int currentCount60, long nowMs,
                                      boolean deviceLocked, boolean hasOtpToken,
                                      DetectionConfig config) {
        if (!config.adaptiveEnabled) {
            return new AnomalyAssessment(0, DEFAULT_COLD_START_EMA, 0.5d, false);
        }

        SimBaseline baseline = baselinesBySim.computeIfAbsent(simContext, SimBaseline::new);
        int points = 0;

        if (baseline.sampleCount >= MIN_SAMPLES_FOR_ADAPTATION) {
            double threshold = Math.max(baseline.emaRatePerMin + 3.0d * Math.max(baseline.madRatePerMin, 0.5d), 4.0d);
            if (currentCount60 >= threshold * 1.5d) {
                points += 2;
            } else if (currentCount60 >= threshold) {
                points += 1;
            }
        }

        boolean postAttackElevated = nowMs < postAttackElevatedUntilMs;
        if (postAttackElevated && currentCount60 >= 3) {
            points += 1;
        }

        // Screen-lock context is an auxiliary signal only, never standalone proof.
        if (deviceLocked && hasOtpToken && currentCount60 >= 2) {
            points += 1;
        }

        return new AnomalyAssessment(
            Math.min(points, 3),
            baseline.emaRatePerMin,
            baseline.madRatePerMin,
            postAttackElevated
        );
    }

    public boolean recordOutcome(String simContext, int currentCount60, long nowMs,
                              ShieldDecision.EscalationLevel escalation,
                              int riskScore, boolean campaignLockMode,
                              DetectionConfig config) {
        if (escalation == ShieldDecision.EscalationLevel.ATTACK
            || escalation == ShieldDecision.EscalationLevel.LOCKDOWN) {
            postAttackElevatedUntilMs = Math.max(postAttackElevatedUntilMs, nowMs + POST_ATTACK_SENSITIVITY_MS);
            // Attack traffic must NEVER update calm baselines (anti-poisoning).
            return false;
        }

        if (!config.adaptiveEnabled || campaignLockMode
            || escalation == ShieldDecision.EscalationLevel.RECOVERY
            || riskScore >= config.suspiciousScore) {
            return false;
        }

        SimBaseline baseline = baselinesBySim.computeIfAbsent(simContext, SimBaseline::new);
        double observedRate = Math.max(0.0d, (double) currentCount60);

        if (baseline.sampleCount == 0) {
            baseline.emaRatePerMin = observedRate;
        } else {
            baseline.emaRatePerMin = EMA_ALPHA * observedRate + (1.0d - EMA_ALPHA) * baseline.emaRatePerMin;
        }
        baseline.sampleCount += 1;
        baseline.lastCalmTimestampMs = nowMs;

        if (baseline.recentCalmRates.size() >= MAX_SAMPLES_PER_SIM) {
            baseline.recentCalmRates.removeFirst();
        }
        baseline.recentCalmRates.addLast(observedRate);
        baseline.madRatePerMin = computeMad(baseline.recentCalmRates);
        return true;
    }

    public SimBaseline getBaseline(String simContext) {
        return baselinesBySim.get(simContext);
    }

    public void restoreBaseline(String simContext, SimBaseline saved, long nowMs) {
        if (saved == null || !simContext.equals(saved.simContext) || saved.sampleCount < 1
            || saved.lastCalmTimestampMs > nowMs || saved.recentCalmRates.size() > MAX_SAMPLES_PER_SIM
            || !Double.isFinite(saved.emaRatePerMin) || saved.emaRatePerMin < 0
            || !Double.isFinite(saved.madRatePerMin) || saved.madRatePerMin < 0
            || saved.recentCalmRates.stream().anyMatch(rate -> !Double.isFinite(rate) || rate < 0)) {
            return;
        }
        baselinesBySim.put(simContext, saved);
    }

    public void reset() {
        baselinesBySim.clear();
        postAttackElevatedUntilMs = 0L;
    }

    private static double computeMad(Deque<Double> samples) {
        if (samples.isEmpty()) {
            return 0.5d;
        }
        double[] arr = new double[samples.size()];
        int i = 0;
        for (Double v : samples) {
            arr[i++] = v;
        }
        double median = median(arr);
        double[] devs = new double[arr.length];
        for (int j = 0; j < arr.length; j++) {
            devs[j] = Math.abs(arr[j] - median);
        }
        return median(devs);
    }

    private static double median(double[] values) {
        double[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        int mid = copy.length / 2;
        if (copy.length % 2 == 0) {
            return (copy[mid - 1] + copy[mid]) / 2.0d;
        }
        return copy[mid];
    }
}
