package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.BurstDetector;
import com.smsshield.core.detection.TemplateAnalyzer;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.forensics.SensitiveDataRedactor;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.normalization.SenderNormalizer;
import com.smsshield.core.normalization.TemplateHasher;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Deterministic property-based and performance regression tests for {@code shield-core}.
 */
public class PropertyAndPerformanceRegressionTest {

    @Test
    public void templateHasherAndSenderNormalizer_areDeterministicAndTotalAcrossRandomInputs() {
        Random rng = new Random(0x5A17_2026L);
        char[] alphabet = (
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
            + "\u200B\u200C\uFEFF\u0661\u0662\u0967\u0968 \t\n.,:/-+=@!"
        ).toCharArray();

        for (int i = 0; i < 300; i++) {
            String sender = randomString(rng, alphabet, rng.nextInt(48));
            String body = randomString(rng, alphabet, rng.nextInt(400));

            String normA = SenderNormalizer.clusterKey(sender);
            String normB = SenderNormalizer.clusterKey(sender);
            assertNotNull(normA);
            assertEquals(normA, normB);

            String hashA = TemplateHasher.messageHash(body);
            String hashB = TemplateHasher.messageHash(body);
            assertNotNull(hashA);
            assertEquals(hashA, hashB);
        }
    }

    @Test
    public void shieldOffAndWhitelistedSenderInvariants_holdAcrossRandomizedTraffic() {
        Random rng = new Random(0xBEEF_1234L);
        CoreShieldEngine offEngine = new CoreShieldEngine(DetectionConfig.defaults());
        StubTrustPort offTrust = new StubTrustPort(false, false);
        InMemoryRep rep = new InMemoryRep();
        InMemoryCamp camp = new InMemoryCamp();

        for (int i = 0; i < 200; i++) {
            String sender = i % 2 == 0 ? "VM-BANK-S" : "+1555" + (1000000 + rng.nextInt(8999999));
            String body = "OTP " + (1000 + rng.nextInt(899999)) + " #" + i;
            ShieldDecision d = offEngine.evaluate(
                new SmsEvent(sender, body, "slot_" + (i % 2), 1_700_000_000_000L + i * 50L),
                offTrust, rep, camp
            );
            assertNotNull(d);
            assertNotNull(d.action);
            assertNotNull(d.escalation);
            assertNotNull(d.reason);
            assertEquals(ShieldDecision.Action.ALLOW, d.action);
            assertFalse(d.shouldSuppressDelivery());
        }

        CoreShieldEngine whitelistEngine = new CoreShieldEngine(DetectionConfig.defaults());
        StubTrustPort whitelistTrust = new StubTrustPort(true, true);
        for (int i = 0; i < 50; i++) {
            ShieldDecision d = whitelistEngine.evaluate(
                new SmsEvent("TRUSTED-SENDER", "Hey, checking in #" + i, "slot_0", 1_700_000_100_000L + i * 10_000L),
                whitelistTrust, new InMemoryRep(), new InMemoryCamp()
            );
            assertEquals(ShieldDecision.Action.ALLOW, d.action);
        }
    }

    @Test
    public void redactor_neverLeaksOtpsOrUnescapedCsvFormulasAcrossRandomizedSamples() {
        Random rng = new Random(0xCAFE_9999L);
        char[] formulaPrefixes = new char[]{'=', '+', '-', '@'};
        for (int i = 0; i < 200; i++) {
            String otp = Integer.toString(1000 + rng.nextInt(999999));
            String msg = "Your verification code is " + otp + " valid for 5 mins";
            String redacted = SensitiveDataRedactor.redactOtps(msg);
            assertFalse("OTP leaked in redacted output", redacted.contains(otp));

            char prefix = formulaPrefixes[i % formulaPrefixes.length];
            String cell = (i % 3 == 0 ? "\t" : "") + prefix + "CMD('calc'" + i + ")";
            String safe = SensitiveDataRedactor.neutralizeCsvCell(cell);
            assertTrue("CSV formula must be neutralized: " + safe, safe.startsWith("\"'"));
        }
    }

    @Test
    public void engineThroughput_processesTwoThousandMixedEventsWithinBudget() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        StubTrustPort trust = new StubTrustPort(true, false);
        InMemoryRep rep = new InMemoryRep();
        InMemoryCamp camp = new InMemoryCamp();

        long base = 1_700_000_500_000L;
        long startNs = System.nanoTime();
        for (int i = 0; i < 2_000; i++) {
            String sender = (i % 10 == 0) ? "+1555010" + (1000 + (i % 5)) : "VM-BOMB" + (i % 40) + "-S";
            String body = (i % 10 == 0)
                ? "Hey, are we still on for dinner at " + (6 + (i % 3)) + "?"
                : (100000 + (i % 900000)) + " is your OTP to login.";
            ShieldDecision d = engine.evaluate(
                new SmsEvent(sender, body, "slot_" + (i % 2), base + (i * 150L)),
                trust, rep, camp
            );
            assertNotNull(d);
        }
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        assertTrue("2,000 events took too long: " + elapsedMs + "ms", elapsedMs < 5_000L);
    }

    @Test
    public void burstDetectorAndTemplateAnalyzer_keepCachesBoundedAndAccurate() {
        BurstDetector burst = new BurstDetector();
        for (int i = 0; i < 1_000; i++) {
            burst.consumeUnknownToken("ROTATING-" + i, 1_700_000_000_000L + i * 10L);
        }
        assertTrue("unknownSenderBuckets must stay bounded", burst.unknownSenderBucketCount() <= 256);

        TemplateAnalyzer analyzer = new TemplateAnalyzer();
        DetectionConfig cfg = DetectionConfig.defaults();
        long now = 1_700_000_000_000L;
        analyzer.record("grp1", "VM-A", "1234 is your OTP for Portal", now, cfg);
        analyzer.record("grp2", "VM-B", "5678 is your OTP for Portal", now + 500L, cfg);
        assertEquals(2, analyzer.nearTemplateCount("9012 is your OTP for Portal", now + 1_000L, cfg));
    }

    private static String randomString(Random rng, char[] alphabet, int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(alphabet[rng.nextInt(alphabet.length)]);
        }
        return sb.toString();
    }

    private static final class StubTrustPort implements TrustContextPort {
        private final boolean shieldOn;
        private final boolean whitelisted;

        StubTrustPort(boolean shieldOn, boolean whitelisted) {
            this.shieldOn = shieldOn;
            this.whitelisted = whitelisted;
        }

        @Override public boolean isShieldOn() { return shieldOn; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return whitelisted; }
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

    private static final class InMemoryRep implements ReputationRepository {
        private final Map<String, Integer> scores = new HashMap<>();

        @Override public int loadClusterRisk(String cluster) { return scores.getOrDefault(cluster, 0); }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {
            if (action != ShieldDecision.Action.ALLOW) {
                scores.put(cluster, loadClusterRisk(cluster) + 1);
            }
        }
    }

    private static final class InMemoryCamp implements CampaignRepository {
        @Override public void recordCampaign(String id, String hash, String cluster,
                                           ShieldDecision.EscalationLevel esc, int count, long now) {}
    }
}
