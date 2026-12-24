package com.smsshield.core.detection;

import com.smsshield.core.ports.TrustContextPort;
import com.smsshield.core.state.SlidingWindow;

import java.util.Deque;

/**
 * Evaluates per-sender recent frequency and behavioral trust-promotion eligibility.
 */
public final class SenderAnalyzer {
    public int recentFrequency(String sender, Deque<SlidingWindow.SenderEvent> senderEvents120,
                               TrustContextPort trustPort) {
        if (sender == null || sender.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (SlidingWindow.SenderEvent event : senderEvents120) {
            if (trustPort.sendersMatch(sender, event.sender)) {
                count += 1;
            }
        }
        return count;
    }

    public boolean isBehavioralTrustPromotion(int senderSuccessCount, int senderRecentCount,
                                              boolean hasDomain, boolean trustedByKnownService) {
        return senderSuccessCount >= 2
            && senderRecentCount <= 2
            && !hasDomain
            && !trustedByKnownService;
    }
}
