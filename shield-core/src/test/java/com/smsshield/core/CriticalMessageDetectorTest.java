package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.CriticalMessageDetector;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for Phase 08 {@link CriticalMessageDetector} and fraud-smokescreen defense.
 */
public class CriticalMessageDetectorTest {

    @Test
    public void detectsCriticalCategoriesAndHindiDebit() {
        CriticalMessageDetector detector = new CriticalMessageDetector();

        CriticalMessageDetector.CriticalAssessment debit = detector.analyze(
            "Rs. 25,000 debited from A/C XX1234 via UPI"
        );
        assertTrue(debit.critical);
        assertEquals(CriticalMessageDetector.Category.ACCOUNT_DEBIT, debit.category);
        assertFalse(debit.hasSuspiciousUrl);

        CriticalMessageDetector.CriticalAssessment hindiDebit = detector.analyze(
            "आपके खाते से ₹5000 डेबिट हुए हैं"
        );
        assertTrue(hindiDebit.critical);
        assertEquals(CriticalMessageDetector.Category.ACCOUNT_DEBIT, hindiDebit.category);

        CriticalMessageDetector.CriticalAssessment simSwap = detector.analyze(
            "Your SIM swap request has been initiated for your mobile number."
        );
        assertTrue(simSwap.critical);
        assertEquals(CriticalMessageDetector.Category.SIM_SWAP, simSwap.category);

        CriticalMessageDetector.CriticalAssessment collect = detector.analyze(
            "You have received a UPI collect request of Rs. 9999"
        );
        assertTrue(collect.critical);
        assertEquals(CriticalMessageDetector.Category.UPI_COLLECT, collect.category);

        CriticalMessageDetector.CriticalAssessment mpin = detector.analyze(
            "Your MPIN was changed from a new device login."
        );
        assertTrue(mpin.critical);
        assertEquals(CriticalMessageDetector.Category.SECURITY_CHANGE, mpin.category);
    }

    @Test
    public void nonCriticalPromosAndOrdinaryOtps_doNotTriggerCriticalAlert() {
        CriticalMessageDetector detector = new CriticalMessageDetector();
        assertFalse(detector.analyze("Get 50% off on your next order!").critical);
        assertFalse(detector.analyze("4821 is your OTP to login").critical);
    }

    @Test
    public void criticalAlertDuringActiveLockdownFlood_isSurfacedAndNeverAutoTrusted() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        SmokescreenTrustPort trustPort = new SmokescreenTrustPort();
        long base = 1_700_000_000_000L;

        // Drive engine into LOCKDOWN via 10 rotating-sender flood messages.
        for (int i = 0; i < 10; i++) {
            engine.evaluate(
                new SmsEvent("VM-FLOOD" + i + "-S", (1000 + i) + " is your OTP", "slot_0", base + i * 500L),
                trustPort, new NoopRep(), new NoopCamp()
            );
        }
        assertEquals(ShieldDecision.EscalationLevel.LOCKDOWN, engine.getCurrentEscalation());

        // Real bank debit arrives during LOCKDOWN smokescreen -> MUST be surfaced (ALLOW + criticalAlert).
        ShieldDecision debitDecision = engine.evaluate(
            new SmsEvent("AX-BANKAL-S", "INR 25000 debited from A/C XX1234", "slot_0", base + 6_000L),
            trustPort, new NoopRep(), new NoopCamp()
        );
        assertEquals(ShieldDecision.Action.ALLOW, debitDecision.action);
        assertTrue(debitDecision.criticalAlert);
        assertEquals("ACCOUNT_DEBIT", debitDecision.criticalCategory);
        assertFalse(trustPort.learned.contains("AX-BANKAL-S"));

        // Phishing banking-themed SMS with URL -> surfaced with criticalSuspiciousUrl = true, never trusted.
        ShieldDecision phishDecision = engine.evaluate(
            new SmsEvent("XX-PHISH1-S", "Your MPIN will expire; update at http://fake-bank-kyc.example", "slot_0", base + 7_000L),
            trustPort, new NoopRep(), new NoopCamp()
        );
        assertTrue(phishDecision.criticalAlert);
        assertTrue(phishDecision.criticalSuspiciousUrl);
        assertFalse(trustPort.learned.contains("XX-PHISH1-S"));
    }

    private static final class SmokescreenTrustPort implements TrustContextPort {
        long lockdownUntilMs = 0L;
        final Set<String> learned = new HashSet<>();

        @Override public boolean isShieldOn() { return true; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return false; }
        @Override public boolean isLearnedTrustedSender(String s) { return learned.contains(s); }
        @Override public boolean isContact(String s) { return false; }
        @Override public boolean sendersMatch(String l, String r) { return l != null && l.equalsIgnoreCase(r); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String svc) { return false; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String s) { return 0; }
        @Override public int incrementSenderSuccessCount(String s) { return 1; }
        @Override public void addLearnedTrustedSender(String s) { learned.add(s); }
        @Override public void clearSenderSuccessCount(String s) {}
        @Override public long getSenderLastSuccessMs(String s) { return 0L; }
        @Override public void setSenderLastSuccessMs(String s, long nowMs) {}
        @Override public void revokeLearnedTrustedSender(String s) { learned.remove(s); }
        @Override public long getLockdownMinutes() { return 5L; }
        @Override public long getLockdownUntilMs() { return lockdownUntilMs; }
        @Override public void setLockdownUntilMs(long untilMs) { lockdownUntilMs = untilMs; }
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
