package com.smsshield.core.calls;

import com.smsshield.core.model.ShieldDecision;

/**
 * Platform-independent incoming call metadata for call-bombing screening.
 */
public final class CallEvent {
    public final String callerNumber;
    public final long timestampMs;
    public final ShieldDecision.EscalationLevel smsEscalation;
    public final boolean callScreeningEnabled;
    public final boolean rejectDuringFlood;
    public final boolean emergencyMode;
    public final boolean trustedContact;
    public final boolean whitelisted;

    public CallEvent(String callerNumber, long timestampMs,
                     ShieldDecision.EscalationLevel smsEscalation,
                     boolean callScreeningEnabled, boolean rejectDuringFlood,
                     boolean emergencyMode, boolean trustedContact, boolean whitelisted) {
        this.callerNumber = callerNumber == null ? "" : callerNumber.trim();
        this.timestampMs = timestampMs;
        this.smsEscalation = smsEscalation == null ? ShieldDecision.EscalationLevel.NORMAL : smsEscalation;
        this.callScreeningEnabled = callScreeningEnabled;
        this.rejectDuringFlood = rejectDuringFlood;
        this.emergencyMode = emergencyMode;
        this.trustedContact = trustedContact;
        this.whitelisted = whitelisted;
    }
}
