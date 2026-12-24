package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.detection.BurstDetector;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.normalization.MessageNormalizer;
import com.smsshield.core.normalization.SenderNormalizer;
import com.smsshield.core.normalization.TemplateHasher;
import com.smsshield.core.otp.OtpClassifier;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for Phase 06 Unicode normalization, DLT suffix stripping,
 * near-template Jaccard similarity, burst acceleration, and first-message safety.
 */
public class NormalizationAndDetectionTest {

    @Test
    public void unicodeNfkcZeroWidthAndDigitFolding_produceIdenticalTemplateHash() {
        String plain = "1234 is your OTP for login";
        String zeroWidth = "1\u200B2\u200C3\u200D4 is\u2060 your\uFEFF OTP for login";
        String fullwidth = "\uFF15\uFF16\uFF17\uFF18 is your \uFF2F\uFF34\uFF30 for login";
        String devanagari = "\u0967\u0968\u0969\u096A is your OTP for login";

        String baseHash = TemplateHasher.messageHash(plain);
        assertEquals(baseHash, TemplateHasher.messageHash(zeroWidth));
        assertEquals(baseHash, TemplateHasher.messageHash(fullwidth));
        assertEquals(baseHash, TemplateHasher.messageHash(devanagari));

        assertTrue(OtpClassifier.containsOtpToken(zeroWidth));
        assertTrue(OtpClassifier.containsOtpToken(fullwidth));
        assertTrue(OtpClassifier.containsOtpToken(devanagari));
    }

    @Test
    public void oversizedInput_isBoundedForAnalysisWithoutMutatingOriginalBody() {
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 10_000; i++) {
            huge.append('a');
        }
        String raw = huge.toString();
        SmsEvent event = new SmsEvent("VM-TEST-S", raw, "slot_0", 1_700_000_000_000L);

        assertEquals(10_000, event.body.length());
        assertEquals(MessageNormalizer.MAX_ANALYSIS_CHARS, MessageNormalizer.normalizeForAnalysis(event.body).length());
    }

    @Test
    public void dltSuffixStripping_mergesSameServiceAndAvoidsNumericCollision() {
        assertEquals("maruti", SenderNormalizer.resolveServiceIdentity("5279 is your OTP", "VM-MARUTI-S", "VM"));
        assertEquals("maruti", SenderNormalizer.resolveServiceIdentity("8412 is your OTP", "JD-MARUTI-T", "JD"));
        assertNotEquals(
            SenderNormalizer.resolveServiceIdentity("Hi", "1234", "NUMERIC"),
            SenderNormalizer.resolveServiceIdentity("Hi", "5678", "NUMERIC")
        );
    }

    @Test
    public void nearTemplateJaccardSimilarity_detectsMinorWordingChanges() {
        String a = MessageNormalizer.canonicalTemplateText("1234 is your verification code for login");
        String b = MessageNormalizer.canonicalTemplateText("5678 is your verification code for account login");
        double sim = TemplateHasher.jaccardSimilarity(a, b);
        assertTrue("Expected Jaccard >= 0.75, got " + sim, sim >= 0.75d);
    }

    @Test
    public void firstNormalMessageFromUnknownNumber_isAllowed() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        ShieldDecision d = engine.evaluate(
            new SmsEvent("+15550101001", "Hey, are we still meeting at 5?", "slot_0", 1_700_000_000_000L),
            new SimpleTrustPort(),
            new NoopRepRepo(),
            new NoopCampRepo()
        );
        assertEquals(ShieldDecision.Action.ALLOW, d.action);
        assertEquals(ShieldDecision.EscalationLevel.NORMAL, d.escalation);
        assertFalse(d.shouldSuppressDelivery());
    }

    @Test
    public void burstDetector_tracksMediumWindowAndInterarrivalAcceleration() {
        BurstDetector detector = new BurstDetector();
        DetectionConfig config = DetectionConfig.defaults();
        long base = 1_700_000_000_000L;

        detector.record("VM", base, config);
        detector.record("VM", base + 5_000L, config);
        detector.record("VM", base + 10_000L, config);

        assertEquals(3, detector.globalCount300());
        assertEquals(5_000L, detector.minInterarrivalMs());
        assertTrue(detector.burstAcceleration(base + 10_000L) > 0.0d);
    }

    private static final class SimpleTrustPort implements TrustContextPort {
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

    private static final class NoopRepRepo implements ReputationRepository {
        @Override public int loadClusterRisk(String cluster) { return 0; }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {}
    }

    private static final class NoopCampRepo implements CampaignRepository {
        @Override public void recordCampaign(String id, String hash, String cluster, ShieldDecision.EscalationLevel esc, int count, long now) {}
    }
}
