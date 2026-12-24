package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;

/**
 * Determines whether incoming OTP traffic exhibits high-entropy rotating-sender campaign lock.
 */
public final class CampaignDetector {
    public boolean isCampaignLockActive(boolean hasOtpToken, int totalEvents, double entropyRatio,
                                        DetectionConfig config) {
        return hasOtpToken
            && totalEvents >= config.campaignLockMinEvents
            && entropyRatio > config.campaignLockEntropyRatio;
    }
}
