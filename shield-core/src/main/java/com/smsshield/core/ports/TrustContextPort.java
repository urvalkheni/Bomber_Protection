package com.smsshield.core.ports;

/**
 * Platform port providing settings, contact/whitelist trust, and OEM/device flags.
 */
public interface TrustContextPort {
    boolean isShieldOn();

    boolean isContactsOnly();

    boolean isStrictPolicy();

    boolean isWhitelisted(String sender);

    boolean isLearnedTrustedSender(String sender);

    boolean isContact(String sender);

    boolean sendersMatch(String left, String right);

    boolean isExpectOtpWindowActive(long nowMs, String serviceIdentity);

    int getExpectOtpMaxMessages();

    int getSenderSuccessCount(String sender);

    int incrementSenderSuccessCount(String sender);

    void addLearnedTrustedSender(String sender);

    void clearSenderSuccessCount(String sender);

    long getSenderLastSuccessMs(String sender);

    void setSenderLastSuccessMs(String sender, long nowMs);

    void revokeLearnedTrustedSender(String sender);

    long getLockdownMinutes();

    long getLockdownUntilMs();

    void setLockdownUntilMs(long untilMs);

    long getAttackCooldownMs();

    boolean isMiuiHyperOsDevice();

    default boolean isFraudAlertEnabled() {
        return true;
    }

    default boolean isDeviceLocked() {
        return false;
    }
}
