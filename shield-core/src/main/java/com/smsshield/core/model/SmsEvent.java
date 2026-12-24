package com.smsshield.core.model;

/**
 * Platform-independent representation of an incoming SMS event.
 */
public final class SmsEvent {
    public final String sender;
    public final String body;
    public final String simContext;
    public final long timestampMs;

    public SmsEvent(String sender, String body, String simContext, long timestampMs) {
        this.sender = sender == null ? "" : sender.trim();
        this.body = body == null ? "" : body.trim();
        this.simContext = simContext == null ? "sim_unknown" : simContext;
        this.timestampMs = timestampMs;
    }
}
