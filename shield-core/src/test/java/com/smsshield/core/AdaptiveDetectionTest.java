package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.AnomalyDetector;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;
import com.smsshield.core.scoring.ConfidenceScorer;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM tests for Phase 10 {@link AnomalyDetector}, {@link ConfidenceScorer},
 * baseline poisoning resistance, static fallback, and deterministic replay.
 */
public class AdaptiveDetectionTest {

    @Test
    public void attackTraffic_neverPoisonsCalmBehavioralBaseline() {
        AnomalyDetector detector = new AnomalyDetector();
        DetectionConfig config = DetectionConfig.defaults();
        long base = 1_700_000_000_000L;

        // 12 calm samples at rate 1/min.
        for (int i = 0; i < 12; i++) {
            detector.recordOutcome("slot_0", 1, base + i * 60_000L, ShieldDecision.EscalationLevel.NORMAL, 0, false, config);
        }
        double emaBefore = detector.getBaseline("slot_0").emaRatePerMin;
        int samplesBefore = detector.getBaseline("slot_0").sampleCount;

        // 20 attack events at rate 25/min must NOT alter baseline.
        for (int i = 0; i < 20; i++) {
            detector.recordOutcome("slot_0", 25, base + 800_000L + i * 1_000L, ShieldDecision.EscalationLevel.ATTACK, 10, true, config);
        }
        assertEquals(samplesBefore, detector.getBaseline("slot_0").sampleCount);
        assertEquals(emaBefore, detector.getBaseline("slot_0").emaRatePerMin, 0.0001d);
    }

    @Test
    public void staticFallbackVsAdaptive_bothAllowNormalTrafficAndReplayDeterministically() {
        List<SmsEvent> normalEvents = new ArrayList<>();
        long base = 1_700_000_000_000L;
        for (int i = 0; i < 6; i++) {
            normalEvents.add(new SmsEvent("+1555010100" + i, "Meeting at " + (i + 1) + "pm", "slot_0", base + i * 120_000L));
        }

        CoreShieldEngine staticEngine = new CoreShieldEngine(DetectionConfig.staticBaseline());
        CoreShieldEngine adaptiveEngine1 = new CoreShieldEngine(DetectionConfig.defaults());
        CoreShieldEngine adaptiveEngine2 = new CoreShieldEngine(DetectionConfig.defaults());
        AdaptiveTrustPort trustPort = new AdaptiveTrustPort();

        for (SmsEvent e : normalEvents) {
            ShieldDecision s = staticEngine.evaluate(e, trustPort, new NoopRep(), new NoopCamp());
            ShieldDecision a1 = adaptiveEngine1.evaluate(e, trustPort, new NoopRep(), new NoopCamp());
            ShieldDecision a2 = adaptiveEngine2.evaluate(e, trustPort, new NoopRep(), new NoopCamp());

            assertEquals(ShieldDecision.Action.ALLOW, s.action);
            assertEquals(ShieldDecision.Action.ALLOW, a1.action);
            assertEquals(a1.action, a2.action);
            assertEquals(a1.escalation, a2.escalation);
            assertEquals(a1.reason, a2.reason);
        }
    }

    @Test
    public void deviceLocked_actsAsAuxiliarySignalOnlyNeverStandaloneProof() {
        AnomalyDetector detector = new AnomalyDetector();
        DetectionConfig config = DetectionConfig.defaults();

        // Single OTP while locked -> 0 adaptive points (never blocks a single legitimate OTP).
        AnomalyDetector.AnomalyAssessment single = detector.evaluate("slot_0", 1, 1_000L, true, true, config);
        assertEquals(0, single.adaptiveRiskPoints);

        // 2+ OTPs in 60s while locked -> +1 auxiliary risk point.
        AnomalyDetector.AnomalyAssessment burst = detector.evaluate("slot_0", 2, 2_000L, true, true, config);
        assertEquals(1, burst.adaptiveRiskPoints);
        assertFalse(burst.postAttackElevated);
    }

    @Test
    public void confidenceScorer_producesBoundedCalibratedBand() {
        ConfidenceScorer scorer = new ConfidenceScorer();
        ConfidenceScorer.ConfidenceResult highRisk = scorer.evaluate(0, 10, 2);
        assertTrue(highRisk.rawMargin < 0);
        assertEquals(ConfidenceScorer.ConfidenceBand.HIGH, highRisk.band);
        assertTrue(highRisk.calibratedPercent >= 80 && highRisk.calibratedPercent <= 99);
    }

    private static final class AdaptiveTrustPort implements TrustContextPort {
        @Override public boolean isShieldOn() { return true; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return false; }
        @Override public boolean isLearnedTrustedSender(String s) { return false; }
        @Override public boolean isContact(String s) { return false; }
        @Override public boolean sendersMatch(String l, String r) { return l != null && l.equalsIgnoreCase(r); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String svc) { return false; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String s) { return 0; }
        @Override public int incrementSenderSuccessCount(String s) { return 1; }
        @Override public void addLearnedTrustedSender(String s) {}
        @Override public void clearSenderSuccessCount(String s) {}
        @Override public long getSenderLastSuccessMs(String s) { return 0L; }
        @Override public void setSenderLastSuccessMs(String s, long nowMs) {}
        @Override public void revokeLearnedTrustedSender(String s) {}
        @Override public long getLockdownMinutes() { return 5L; }
        @Override public long getLockdownUntilMs() { return 0L; }
        @Override public void setLockdownUntilMs(long untilMs) {}
        @Override public long getAttackCooldownMs() { return 180_000L; }
        @Override public boolean isMiuiHyperOsDevice() { return false; }
    }

    private static final class NoopRep implements ReputationRepository {
        @Override public int loadClusterRisk(String cluster) { return 0; }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {}
    }

    private static final class NoopCamp implements CampaignRepository {
        @Override public void recordCampaign(String id, String hash, String cluster, ShieldDecision.EscalationLevel esc, int count, long now) {}
    }
}
