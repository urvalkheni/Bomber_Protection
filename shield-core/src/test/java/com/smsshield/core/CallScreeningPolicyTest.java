package com.smsshield.core;

import com.smsshield.core.calls.CallDecision;
import com.smsshield.core.calls.CallEvent;
import com.smsshield.core.calls.CallScreeningPolicy;
import com.smsshield.core.model.ShieldDecision;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM tests for Phase 09 {@link CallScreeningPolicy}.
 */
public class CallScreeningPolicyTest {

    @Test
    public void disabledCallScreening_alwaysAllows() {
        CallScreeningPolicy policy = new CallScreeningPolicy();
        CallDecision d = policy.evaluate(new CallEvent(
            "+15550101111", 1_700_000_000_000L,
            ShieldDecision.EscalationLevel.LOCKDOWN,
            false, true, true, false, false
        ));
        assertEquals(CallDecision.CallAction.ALLOW, d.action);
        assertEquals("call_screening_disabled", d.reason);
    }

    @Test
    public void trustedContactAndWhitelist_areAlwaysPreservedEvenInEmergencyOrLockdown() {
        CallScreeningPolicy policy = new CallScreeningPolicy();
        CallDecision contact = policy.evaluate(new CallEvent(
            "+15550101111", 1_700_000_000_000L,
            ShieldDecision.EscalationLevel.LOCKDOWN,
            true, true, true, true, false
        ));
        CallDecision whitelisted = policy.evaluate(new CallEvent(
            "+15550102222", 1_700_000_001_000L,
            ShieldDecision.EscalationLevel.LOCKDOWN,
            true, true, true, false, true
        ));
        assertEquals(CallDecision.CallAction.ALLOW, contact.action);
        assertEquals(CallDecision.CallAction.ALLOW, whitelisted.action);
    }

    @Test
    public void unknownCallerDuringSmsFlood_isSilencedOrRejectedPerPolicy() {
        CallScreeningPolicy policy = new CallScreeningPolicy();
        CallDecision silenced = policy.evaluate(new CallEvent(
            "+15550103333", 1_700_000_000_000L,
            ShieldDecision.EscalationLevel.ATTACK,
            true, false, false, false, false
        ));
        assertEquals(CallDecision.CallAction.SILENCE, silenced.action);
        assertTrue(silenced.correlatedWithSmsFlood);

        CallDecision rejected = policy.evaluate(new CallEvent(
            "+15550104444", 1_700_000_001_000L,
            ShieldDecision.EscalationLevel.LOCKDOWN,
            true, true, false, false, false
        ));
        assertEquals(CallDecision.CallAction.REJECT, rejected.action);
        assertTrue(rejected.correlatedWithSmsFlood);
    }

    @Test
    public void repeatedUnknownCallBurst_triggersCallBurstDetected() {
        CallScreeningPolicy policy = new CallScreeningPolicy();
        long base = 1_700_000_000_000L;

        CallDecision c1 = policy.evaluate(new CallEvent(
            "+15550105555", base, ShieldDecision.EscalationLevel.NORMAL,
            true, false, false, false, false
        ));
        CallDecision c2 = policy.evaluate(new CallEvent(
            "+15550105555", base + 2_000L, ShieldDecision.EscalationLevel.NORMAL,
            true, false, false, false, false
        ));
        CallDecision c3 = policy.evaluate(new CallEvent(
            "+15550105555", base + 4_000L, ShieldDecision.EscalationLevel.NORMAL,
            true, false, false, false, false
        ));

        assertEquals(CallDecision.CallAction.ALLOW, c1.action);
        assertEquals(CallDecision.CallAction.ALLOW, c2.action);
        assertEquals(CallDecision.CallAction.SILENCE, c3.action);
        assertEquals("call_burst_detected", c3.reason);
        assertFalse(c3.correlatedWithSmsFlood);
    }
}
