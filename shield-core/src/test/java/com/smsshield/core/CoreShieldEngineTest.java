package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.normalization.SenderNormalizer;
import com.smsshield.core.normalization.TemplateHasher;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM unit tests for {@code shield-core} with zero Android framework dependencies.
 */
public class CoreShieldEngineTest {
    private CoreShieldEngine engine;
    private FakeTrustContextPort trustPort;
    private FakeReputationRepository reputationRepo;
    private FakeCampaignRepository campaignRepo;

    @Before
    public void setUp() {
        engine = new CoreShieldEngine(DetectionConfig.defaults());
        trustPort = new FakeTrustContextPort();
        reputationRepo = new FakeReputationRepository();
        campaignRepo = new FakeCampaignRepository();
    }

    @Test
    public void shieldOff_allowsAll() {
        trustPort.shieldOn = false;
        ShieldDecision d = engine.evaluate(
            new SmsEvent("VM-TEST-S", "1234 is your OTP", "slot_0", 1_000_000L),
            trustPort, reputationRepo, campaignRepo
        );
        assertEquals(ShieldDecision.Action.ALLOW, d.action);
        assertFalse(d.shouldSuppressDelivery());
    }

    @Test
    public void rotatingSenderOtpFlood_selectsPrimaryQuarantinesRestAndEscalates() {
        long base = 1_700_000_000_000L;
        String[] senders = {
            "VM-SHOP01-S", "JK-SHOP02-S", "BZ-SHOP03-S", "AD-SHOP04-S",
            "AX-SHOP05-S", "BP-SHOP06-S", "JD-SHOP07-S", "QP-SHOP08-S",
            "VK-SHOP09-S", "TM-SHOP10-S", "VM-SHOP11-S", "JK-SHOP12-S"
        };

        ShieldDecision first = engine.evaluate(
            new SmsEvent(senders[0], "1111 is your OTP to submit your query", "slot_0", base),
            trustPort, reputationRepo, campaignRepo
        );
        assertEquals(ShieldDecision.Action.ALLOW, first.action);
        assertEquals("otp_primary_selected", first.reason);

        int quarantined = 0;
        ShieldDecision last = first;
        for (int i = 1; i < senders.length; i++) {
            last = engine.evaluate(
                new SmsEvent(senders[i], (1111 + i) + " is your OTP to submit your query", "slot_0", base + i * 1_500L),
                trustPort, reputationRepo, campaignRepo
            );
            if (last.action == ShieldDecision.Action.QUARANTINED) {
                quarantined++;
            }
        }

        // Cross-prefix DLT senders (VM, JK, BZ, ...) each start a distinct serviceIdentity group
        // until CAMPAIGN_LOCK_MIN_EVENTS (7) triggers campaignLockMode, quarantining the rest.
        assertTrue("Expected at least 5 rotating flood OTPs to be quarantined after campaignLock, got " + quarantined, quarantined >= 5);
        assertTrue(engine.isPanicModeActive());
        assertTrue(
            last.escalation == ShieldDecision.EscalationLevel.ATTACK
                || last.escalation == ShieldDecision.EscalationLevel.LOCKDOWN
        );
        assertEquals(DetectionConfig.DEFAULT_CONFIG_VERSION, last.configVersion);
    }

    @Test
    public void normalization_producesIdenticalHashForDigitVariants() {
        String h1 = TemplateHasher.messageHash("1234 is your OTP");
        String h2 = TemplateHasher.messageHash("9876 is your OTP");
        assertEquals(h1, h2);
        assertEquals("VM", SenderNormalizer.clusterKey("VM-MARUTI-S"));
        assertEquals("NUMERIC", SenderNormalizer.clusterKey("+919876543210"));
    }

    @Test
    public void expectOtpWindow_allowsSameSenderResend() {
        long base = 1_700_000_000_000L;
        trustPort.expectOtpUntilMs = base + 60_000L;

        ShieldDecision d1 = engine.evaluate(
            new SmsEvent("VM-SERVIC-S", "1234 is your OTP for example.com", "slot_0", base + 1_000L),
            trustPort, reputationRepo, campaignRepo
        );
        ShieldDecision d2 = engine.evaluate(
            new SmsEvent("VM-SERVIC-S", "5678 is your OTP for example.com", "slot_0", base + 3_000L),
            trustPort, reputationRepo, campaignRepo
        );
        assertEquals(ShieldDecision.Action.ALLOW, d1.action);
        assertEquals(ShieldDecision.Action.ALLOW, d2.action);
        assertTrue(
            "Expected otp_resend_same_sender or otp_primary_override_protected, got " + d2.reason,
            "otp_resend_same_sender".equals(d2.reason)
                || "otp_primary_override_protected".equals(d2.reason)
        );
    }

    private static final class FakeTrustContextPort implements TrustContextPort {
        boolean shieldOn = true;
        boolean contactsOnly = false;
        boolean strictPolicy = true;
        long expectOtpUntilMs = 0L;
        long lockdownUntilMs = 0L;
        final Set<String> whitelist = new HashSet<>();
        final Set<String> learned = new HashSet<>();
        final Map<String, Integer> successCounts = new HashMap<>();

        @Override public boolean isShieldOn() { return shieldOn; }
        @Override public boolean isContactsOnly() { return contactsOnly; }
        @Override public boolean isStrictPolicy() { return strictPolicy; }
        @Override public boolean isWhitelisted(String sender) { return whitelist.contains(sender); }
        @Override public boolean isLearnedTrustedSender(String sender) { return learned.contains(sender); }
        @Override public boolean isContact(String sender) { return false; }
        @Override public boolean sendersMatch(String left, String right) { return left != null && left.equalsIgnoreCase(right); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String serviceIdentity) { return nowMs < expectOtpUntilMs; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String sender) { return successCounts.getOrDefault(sender, 0); }
        @Override public int incrementSenderSuccessCount(String sender) {
            int next = getSenderSuccessCount(sender) + 1;
            successCounts.put(sender, next);
            return next;
        }
        @Override public void addLearnedTrustedSender(String sender) { learned.add(sender); }
        @Override public void clearSenderSuccessCount(String sender) { successCounts.remove(sender); }
        @Override public long getSenderLastSuccessMs(String sender) { return 0L; }
        @Override public void setSenderLastSuccessMs(String sender, long nowMs) {}
        @Override public void revokeLearnedTrustedSender(String sender) { learned.remove(sender); }
        @Override public long getLockdownMinutes() { return 5L; }
        @Override public long getLockdownUntilMs() { return lockdownUntilMs; }
        @Override public void setLockdownUntilMs(long untilMs) { lockdownUntilMs = untilMs; }
        @Override public long getAttackCooldownMs() { return 180_000L; }
        @Override public boolean isMiuiHyperOsDevice() { return false; }
    }

    private static final class FakeReputationRepository implements ReputationRepository {
        @Override public int loadClusterRisk(String cluster) { return 0; }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {}
    }

    private static final class FakeCampaignRepository implements CampaignRepository {
        @Override public void recordCampaign(String campaignId, String messageHash, String cluster,
                                             ShieldDecision.EscalationLevel escalation, int uniqueSenderCount, long nowMs) {}
    }
}
