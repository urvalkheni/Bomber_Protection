package com.smsshield.core.policy;

import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Companion-mode and Android 15+ redacted-notification fallback policy.
 * Never treats every redacted notification as an OTP; requires multi-sender
 * burst evidence before recommending suppression.
 */
public final class CompanionProtectionPolicy {
    public enum ProtectionMode {
        FULL_DEFAULT_SMS,
        COMPANION_NOTIFICATION
    }

    private static final long WINDOW_120S_MS = 120_000L;
    private static final int REDACTED_BURST_MIN_COUNT = 5;
    private static final int REDACTED_BURST_MIN_SENDERS = 4;

    private final Deque<SlidingWindow.SenderEvent> recentRedacted120 = new ArrayDeque<>();

    public static boolean isRedactedNotificationText(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.trim().toLowerCase(Locale.US);
        return lower.contains("sensitive notification content hidden")
            || lower.contains("redacted")
            || lower.equals("new message");
    }

    public synchronized boolean shouldSuppressCompanionRedacted(String senderTitle, String text, long nowMs) {
        SlidingWindow.trimSenderEvents(recentRedacted120, nowMs, WINDOW_120S_MS);
        String safeSender = (senderTitle == null || senderTitle.trim().isEmpty())
            ? "UNKNOWN"
            : senderTitle.trim().toLowerCase(Locale.US);
        recentRedacted120.addLast(new SlidingWindow.SenderEvent(safeSender, nowMs));

        if (!isRedactedNotificationText(text)) {
            return false;
        }
        if (recentRedacted120.size() < REDACTED_BURST_MIN_COUNT) {
            return false;
        }
        Set<String> uniqueSenders = new HashSet<>();
        for (SlidingWindow.SenderEvent event : recentRedacted120) {
            uniqueSenders.add(event.sender);
        }
        return uniqueSenders.size() >= REDACTED_BURST_MIN_SENDERS;
    }

    public synchronized void reset() {
        recentRedacted120.clear();
    }
}
