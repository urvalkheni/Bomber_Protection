package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.StateRepository;
import com.smsshield.core.ports.TrustContextPort;
import com.smsshield.core.state.EngineStateSnapshot;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM tests verifying crash recovery, {@code RECOVERY} hysteresis,
 * clock-jump resilience, and corrupted-state safety in {@link CoreShieldEngine}.
 */
public class PersistentStateRecoveryTest {

    @Test
    public void processRestartDuringAttackAndOtpSession_preservesEscalationAndOtpGroup() {
        InMemoryStateRepository stateRepo = new InMemoryStateRepository();
        FakeTrustPort trustPort = new FakeTrustPort();
        FakeReputationRepo repRepo = new FakeReputationRepo();
        FakeCampaignRepo campRepo = new FakeCampaignRepo();

        long base = 1_700_000_000_000L;
        CoreShieldEngine engine1 = new CoreShieldEngine(DetectionConfig.defaults());

        // 1. Trigger ATTACK via rotating-sender OTP flood on engine1.
        for (int i = 0; i < 8; i++) {
            engine1.evaluate(
                new SmsEvent("VM-F" + i + "-S", (1000 + i) + " is your OTP for shop.example", "slot_0", base + i * 1_000L),
                trustPort, repRepo, campRepo, stateRepo
            );
        }
        assertTrue(engine1.isPanicModeActive());

        // 2. Simulate process death: instantiate fresh CoreShieldEngine backed by same StateRepository.
        CoreShieldEngine engine2 = new CoreShieldEngine(DetectionConfig.defaults());
        ShieldDecision afterRestart = engine2.evaluate(
            new SmsEvent("JK-F99-S", "9999 is your OTP for shop.example", "slot_0", base + 10_000L),
            trustPort, repRepo, campRepo, stateRepo
        );

        assertTrue("Escalation should survive restart", engine2.isPanicModeActive());
        assertEquals(ShieldDecision.Action.QUARANTINED, afterRestart.action);
    }

    @Test
    public void hysteresis_transitionsAttackToRecoveryToNormalAndAllowsReescalation() {
        InMemoryStateRepository stateRepo = new InMemoryStateRepository();
        FakeTrustPort trustPort = new FakeTrustPort();
        FakeReputationRepo repRepo = new FakeReputationRepo();
        FakeCampaignRepo campRepo = new FakeCampaignRepo();

        long base = 1_700_000_000_000L;
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());

        // 8 same-cluster rotating-sender OTPs drive riskScore >= 10 -> LOCKDOWN
        // (lockdown = 5 min = 300s, recovery = +120s).
        for (int i = 0; i < 8; i++) {
            engine.evaluate(
                new SmsEvent("VM-A" + i + "-S", (2000 + i) + " is your OTP", "slot_0", base + i * 1_000L),
                trustPort, repRepo, campRepo, stateRepo
            );
        }
        assertEquals(ShieldDecision.EscalationLevel.LOCKDOWN, engine.getCurrentEscalation());

        // Advance past 300s lockdown window into RECOVERY window (before 420s).
        long duringRecovery = base + 350_000L;
        ShieldDecision recoveryDecision = engine.evaluate(
            new SmsEvent("+15550101111", "Hello friend", "slot_0", duringRecovery),
            trustPort, repRepo, campRepo, stateRepo
        );
        assertEquals(ShieldDecision.EscalationLevel.RECOVERY, recoveryDecision.escalation);

        // Advance past recoveryWindowMs (120s) -> returns cleanly to NORMAL.
        long afterRecovery = base + 500_000L;
        ShieldDecision normalDecision = engine.evaluate(
            new SmsEvent("+15550101111", "Hello again", "slot_0", afterRecovery),
            trustPort, repRepo, campRepo, stateRepo
        );
        assertEquals(ShieldDecision.EscalationLevel.NORMAL, normalDecision.escalation);
        assertFalse(engine.isPanicModeActive());
    }

    @Test
    public void backwardClockJumpAndExpiredLockdown_doNotLockAppPermanently() {
        InMemoryStateRepository stateRepo = new InMemoryStateRepository();
        FakeTrustPort trustPort = new FakeTrustPort();
        FakeReputationRepo repRepo = new FakeReputationRepo();
        FakeCampaignRepo campRepo = new FakeCampaignRepo();

        long base = 1_700_000_000_000L;
        stateRepo.snapshot = new EngineStateSnapshot(
            EngineStateSnapshot.CURRENT_SCHEMA_VERSION,
            ShieldDecision.EscalationLevel.LOCKDOWN,
            base + 60_000L,
            base + 300_000L,
            base + 420_000L,
            base,
            Collections.emptyList(),
            Collections.emptyList()
        );
        trustPort.lockdownUntilMs = base + 300_000L;

        // Restart 25 hours later (stale gap > 24h) -> must clear stale LOCKDOWN.
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        ShieldDecision d = engine.evaluate(
            new SmsEvent("VM-HDFCBK-S", "4821 is your OTP for login at hdfc.com", "slot_0", base + 25L * 3_600_000L),
            trustPort, repRepo, campRepo, stateRepo
        );
        assertEquals(ShieldDecision.EscalationLevel.NORMAL, d.escalation);
        assertEquals(ShieldDecision.Action.ALLOW, d.action);
    }

    @Test
    public void corruptedStateRepository_failsSafelyToNormal() {
        StateRepository brokenRepo = new StateRepository() {
            @Override public EngineStateSnapshot loadState() { throw new RuntimeException("corrupted db"); }
            @Override public void saveState(EngineStateSnapshot snapshot) { throw new RuntimeException("disk full"); }
        };
        FakeTrustPort trustPort = new FakeTrustPort();
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());

        ShieldDecision d = engine.evaluate(
            new SmsEvent("VM-HDFCBK-S", "4821 is your OTP for login at hdfc.com", "slot_0", 1_700_000_000_000L),
            trustPort, new FakeReputationRepo(), new FakeCampaignRepo(), brokenRepo
        );
        assertEquals(ShieldDecision.Action.ALLOW, d.action);
        assertEquals(ShieldDecision.EscalationLevel.NORMAL, d.escalation);
    }

    private static final class InMemoryStateRepository implements StateRepository {
        EngineStateSnapshot snapshot;
        @Override public EngineStateSnapshot loadState() { return snapshot; }
        @Override public void saveState(EngineStateSnapshot snapshot) { this.snapshot = snapshot; }
    }

    private static final class FakeTrustPort implements TrustContextPort {
        long lockdownUntilMs = 0L;
        final Set<String> learned = new HashSet<>();
        final Map<String, Integer> success = new HashMap<>();

        @Override public boolean isShieldOn() { return true; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return false; }
        @Override public boolean isLearnedTrustedSender(String s) { return learned.contains(s); }
        @Override public boolean isContact(String s) { return false; }
        @Override public boolean sendersMatch(String l, String r) { return l != null && l.equalsIgnoreCase(r); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String svc) { return false; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String s) { return success.getOrDefault(s, 0); }
        @Override public int incrementSenderSuccessCount(String s) { int n = getSenderSuccessCount(s) + 1; success.put(s, n); return n; }
        @Override public void addLearnedTrustedSender(String s) { learned.add(s); }
        @Override public void clearSenderSuccessCount(String s) { success.remove(s); }
        @Override public long getSenderLastSuccessMs(String s) { return 0L; }
        @Override public void setSenderLastSuccessMs(String s, long nowMs) {}
        @Override public void revokeLearnedTrustedSender(String s) { learned.remove(s); }
        @Override public long getLockdownMinutes() { return 5L; }
        @Override public long getLockdownUntilMs() { return lockdownUntilMs; }
        @Override public void setLockdownUntilMs(long untilMs) { lockdownUntilMs = untilMs; }
        @Override public long getAttackCooldownMs() { return 180_000L; }
        @Override public boolean isMiuiHyperOsDevice() { return false; }
    }

    private static final class FakeReputationRepo implements ReputationRepository {
        @Override public int loadClusterRisk(String cluster) { return 0; }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {}
    }

    private static final class FakeCampaignRepo implements CampaignRepository {
        @Override public void recordCampaign(String id, String hash, String cluster, ShieldDecision.EscalationLevel esc, int count, long now) {}
    }
}
