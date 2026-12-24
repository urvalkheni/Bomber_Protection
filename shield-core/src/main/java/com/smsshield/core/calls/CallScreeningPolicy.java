package com.smsshield.core.calls;

import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Evaluates incoming call-bombing patterns and correlates them with SMS flood escalation.
 * Preserves trusted contacts and whitelisted callers under all conditions.
 */
public final class CallScreeningPolicy {
    private static final long WINDOW_120S_MS = 120_000L;
    private static final int MAX_TRACKED_CALLS = 100;
    private static final int CALL_BURST_GLOBAL_LIMIT = 5;
    private static final int CALL_BURST_SAME_CALLER_LIMIT = 3;

    private final Deque<SlidingWindow.SenderEvent> recentCalls120 = new ArrayDeque<>();

    public synchronized CallDecision evaluate(CallEvent event) {
        if (!event.callScreeningEnabled) {
            return new CallDecision(CallDecision.CallAction.ALLOW, "call_screening_disabled", false, 0);
        }

        if (event.trustedContact || event.whitelisted) {
            return new CallDecision(CallDecision.CallAction.ALLOW, "trusted_caller", false, recentCalls120.size());
        }

        recordCall(event.callerNumber, event.timestampMs);
        int globalCount = recentCalls120.size();
        int sameCallerCount = countSameCaller(event.callerNumber);

        boolean smsFloodActive = event.smsEscalation == ShieldDecision.EscalationLevel.ATTACK
            || event.smsEscalation == ShieldDecision.EscalationLevel.LOCKDOWN;

        if (event.emergencyMode) {
            return new CallDecision(CallDecision.CallAction.REJECT, "emergency_call_lockdown", smsFloodActive, globalCount);
        }

        if (smsFloodActive) {
            CallDecision.CallAction action = event.rejectDuringFlood
                ? CallDecision.CallAction.REJECT
                : CallDecision.CallAction.SILENCE;
            return new CallDecision(action, "sms_flood_correlated_call", true, globalCount);
        }

        if (globalCount >= CALL_BURST_GLOBAL_LIMIT || sameCallerCount >= CALL_BURST_SAME_CALLER_LIMIT) {
            CallDecision.CallAction action = event.rejectDuringFlood
                ? CallDecision.CallAction.REJECT
                : CallDecision.CallAction.SILENCE;
            return new CallDecision(action, "call_burst_detected", false, globalCount);
        }

        return new CallDecision(CallDecision.CallAction.ALLOW, "allowed", false, globalCount);
    }

    public synchronized void reset() {
        recentCalls120.clear();
    }

    private void recordCall(String callerNumber, long nowMs) {
        SlidingWindow.trimSenderEvents(recentCalls120, nowMs, WINDOW_120S_MS);
        if (recentCalls120.size() >= MAX_TRACKED_CALLS) {
            recentCalls120.removeFirst();
        }
        recentCalls120.addLast(new SlidingWindow.SenderEvent(callerNumber, nowMs));
    }

    private int countSameCaller(String callerNumber) {
        if (callerNumber == null || callerNumber.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (SlidingWindow.SenderEvent event : recentCalls120) {
            if (callerNumber.equalsIgnoreCase(event.sender)) {
                count++;
            }
        }
        return count;
    }
}
