package com.smsshield.core;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.forensics.SensitiveDataRedactor;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * Pure-JVM security & input-validation tests for Phase 12.
 */
public class SecurityHardeningTest {

    @Test
    public void malformedControlCharsNullsAndOversizedBodies_doNotCrashOrThrow() {
        CoreShieldEngine engine = new CoreShieldEngine(DetectionConfig.defaults());
        NoopTrustPort trustPort = new NoopTrustPort();
        NoopRep rep = new NoopRep();
        NoopCamp camp = new NoopCamp();

        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 32_768; i++) {
            huge.append('\u200B').append('x');
        }

        ShieldDecision dNull = engine.evaluate(new SmsEvent(null, null, null, 1_000L), trustPort, rep, camp);
        ShieldDecision dCtrl = engine.evaluate(new SmsEvent("\u0000\u202E", "\r\n\t\u0007", "slot\0", 2_000L), trustPort, rep, camp);
        ShieldDecision dHuge = engine.evaluate(new SmsEvent("VM-HUGE-S", huge.toString(), "slot_0", 3_000L), trustPort, rep, camp);

        assertNotNull(dNull);
        assertNotNull(dCtrl);
        assertNotNull(dHuge);
    }

    @Test
    public void redactor_neverLeavesRawOtpsOrFormulaPrefixesExposed() {
        String raw = "Your OTP is 749201 for login";
        String redacted = SensitiveDataRedactor.redactOtps(raw);
        assertFalse(redacted.contains("749201"));

        String formula = "\t=HYPERLINK(\"http://evil.example\",\"click\")";
        String safeCsv = SensitiveDataRedactor.neutralizeCsvCell(formula);
        assertEquals("\"'\\t=HYPERLINK(\"\"http://evil.example\"\",\"\"click\"\")\"".replace("\\t", "\t"), safeCsv);
    }

    private static final class NoopTrustPort implements TrustContextPort {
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
