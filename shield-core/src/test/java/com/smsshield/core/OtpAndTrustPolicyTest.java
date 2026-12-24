package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.otp.OtpClassifier;
import com.smsshield.core.policy.TrustPolicy;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for Phase 07 OTP classification, concurrent OTP requests,
 * anti-poisoning trust promotion, and learned-trust revocation.
 */
public class OtpAndTrustPolicyTest {

    @Test
    public void trustPoisoning_rapidOtpsNeverPromoteToLearnedTrust() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        TrustPortFake trustPort = new TrustPortFake();
        long base = 1_700_000_000_000L;
        String sender = "VM-POISON-S";

        // 5 rapid OTPs (30s apart < minAutoTrustSpacingMs 5 min) must NOT promote.
        for (int i = 0; i < 5; i++) {
            engine.evaluate(
                new SmsEvent(sender, (1000 + i) + " is your OTP for p" + i + ".example", "slot_0", base + i * 30_000L),
                trustPort, new NoopRep(), new NoopCamp()
            );
        }
        assertFalse(trustPort.learned.contains(sender));
    }

    @Test
    public void timeSpacedCleanOtps_promoteAndAbuseRevokesLearnedTrust() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        TrustPortFake trustPort = new TrustPortFake();
        long base = 1_700_000_000_000L;
        String sender = "VM-CLEAN1-S";

        // 5 clean OTPs spaced 10 minutes apart -> promoted to learned trust.
        for (int i = 0; i < 5; i++) {
            ShieldDecision d = engine.evaluate(
                new SmsEvent(sender, (2000 + i) + " is your OTP for clean" + i + ".example", "slot_0", base + i * 600_000L),
                trustPort, new NoopRep(), new NoopCamp()
            );
            assertEquals(ShieldDecision.Action.ALLOW, d.action);
        }
        assertTrue(trustPort.learned.contains(sender));

        // Direct TrustPolicy revocation check when an abusive event occurs.
        TrustPolicy policy = new TrustPolicy();
        policy.revokeIfAbusive(
            sender, true, false, false,
            ShieldDecision.Action.QUARANTINED, 8, DetectionConfig.defaults(), trustPort
        );
        assertFalse(trustPort.learned.contains(sender));
    }

    @Test
    public void concurrentUnrelatedServices_withExpectOtp_areBothAllowedEvenDuringFlood() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        TrustPortFake trustPort = new TrustPortFake();
        long base = 1_700_000_000_000L;

        // Trigger an unrelated flood (8 events).
        for (int i = 0; i < 8; i++) {
            engine.evaluate(
                new SmsEvent("XX-FLOOD" + i + "-S", (3000 + i) + " is your OTP", "slot_0", base + i * 500L),
                trustPort, new NoopRep(), new NoopCamp()
            );
        }

        // User expects OTPs from two unrelated services (hdfc.com and amazon.in).
        trustPort.expectOtpUntilMs = base + 120_000L;
        ShieldDecision hdfc = engine.evaluate(
            new SmsEvent("VM-HDFCBK-S", "4821 is your OTP for hdfc.com", "slot_0", base + 6_000L),
            trustPort, new NoopRep(), new NoopCamp()
        );
        ShieldDecision amazon = engine.evaluate(
            new SmsEvent("JD-AMAZON-S", "9182 is your OTP for amazon.in", "slot_0", base + 7_000L),
            trustPort, new NoopRep(), new NoopCamp()
        );

        assertEquals(ShieldDecision.Action.ALLOW, hdfc.action);
        assertEquals(ShieldDecision.Action.ALLOW, amazon.action);
    }

    @Test
    public void otpClassifier_filtersCurrencyAndMaskedAccountsButDetectsOtps() {
        assertFalse(OtpClassifier.containsOtpToken("Rs. 5000 debited from A/C XX1234"));
        assertFalse(OtpClassifier.containsOtpToken("INR 12000 credited to card 6019****"));
        assertTrue(OtpClassifier.containsOtpToken("4821 is your OTP for login"));
        assertTrue(OtpClassifier.containsOtpToken("<#> Your code is 7391 abcdef123"));
        assertTrue(OtpClassifier.containsOtpToken("Your code @example.com #849201"));
    }

    private static final class TrustPortFake implements TrustContextPort {
        long expectOtpUntilMs = 0L;
        long lockdownUntilMs = 0L;
        final Set<String> learned = new HashSet<>();
        final Map<String, Integer> counts = new HashMap<>();
        final Map<String, Long> lastSuccess = new HashMap<>();

        @Override public boolean isShieldOn() { return true; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return false; }
        @Override public boolean isLearnedTrustedSender(String s) { return learned.contains(s); }
        @Override public boolean isContact(String s) { return false; }
        @Override public boolean sendersMatch(String l, String r) { return l != null && l.equalsIgnoreCase(r); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String svc) { return nowMs < expectOtpUntilMs; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String s) { return counts.getOrDefault(s, 0); }
        @Override public int incrementSenderSuccessCount(String s) { int n = getSenderSuccessCount(s) + 1; counts.put(s, n); return n; }
        @Override public void addLearnedTrustedSender(String s) { learned.add(s); }
        @Override public void clearSenderSuccessCount(String s) { counts.remove(s); lastSuccess.remove(s); }
        @Override public long getSenderLastSuccessMs(String s) { return lastSuccess.getOrDefault(s, 0L); }
        @Override public void setSenderLastSuccessMs(String s, long nowMs) { lastSuccess.put(s, nowMs); }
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
