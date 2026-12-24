package com.smsshield.core.calls;

/**
 * Screening decision for an incoming call.
 */
public final class CallDecision {
    public enum CallAction {
        ALLOW,
        SILENCE,
        REJECT
    }

    public final CallAction action;
    public final String reason;
    public final boolean correlatedWithSmsFlood;
    public final int recentCallCount120s;

    public CallDecision(CallAction action, String reason,
                        boolean correlatedWithSmsFlood, int recentCallCount120s) {
        this.action = action;
        this.reason = reason == null ? "" : reason;
        this.correlatedWithSmsFlood = correlatedWithSmsFlood;
        this.recentCallCount120s = recentCallCount120s;
    }
}
