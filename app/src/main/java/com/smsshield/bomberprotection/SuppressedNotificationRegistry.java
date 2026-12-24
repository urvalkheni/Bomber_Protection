package com.smsshield.bomberprotection;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * Correlates suppressed SMS events with OEM notifications so
 * {@link OemSmsNotificationListenerService} never cancels legitimate notifications.
 */
public final class SuppressedNotificationRegistry {
    private static final long TTL_MS = 30_000L;
    private static final int MAX_ENTRIES = 200;

    private static final class Entry {
        final String normalizedSender;
        final String snippet;
        final long timestampMs;

        Entry(String normalizedSender, String snippet, long timestampMs) {
            this.normalizedSender = normalizedSender;
            this.snippet = snippet;
            this.timestampMs = timestampMs;
        }
    }

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();

    private SuppressedNotificationRegistry() {
    }

    public static synchronized void recordSuppressed(String sender, String body, long nowMs) {
        trim(nowMs);
        String normSender = normalize(sender);
        String snippet = extractSnippet(body);
        if (normSender.isEmpty() && snippet.isEmpty()) {
            return;
        }
        if (ENTRIES.size() >= MAX_ENTRIES) {
            ENTRIES.removeFirst();
        }
        ENTRIES.addLast(new Entry(normSender, snippet, nowMs));
    }

    public static synchronized boolean matchesNotification(String title, String text, long nowMs) {
        trim(nowMs);
        if (ENTRIES.isEmpty()) {
            return false;
        }

        String normTitle = normalize(title);
        String normText = normalize(text);
        if (normTitle.isEmpty() && normText.isEmpty()) {
            return false;
        }

        for (Entry entry : ENTRIES) {
            boolean senderMatched = !entry.normalizedSender.isEmpty()
                && (normTitle.contains(entry.normalizedSender) || normText.contains(entry.normalizedSender));
            boolean bodyMatched = !entry.snippet.isEmpty()
                && normText.contains(entry.snippet);
            if (senderMatched || bodyMatched) {
                return true;
            }
        }
        return false;
    }

    public static synchronized void resetForTest() {
        ENTRIES.clear();
    }

    private static void trim(long nowMs) {
        while (!ENTRIES.isEmpty() && (nowMs - ENTRIES.peekFirst().timestampMs) > TTL_MS) {
            ENTRIES.removeFirst();
        }
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.US).replaceAll("\\s+", " ");
    }

    private static String extractSnippet(String body) {
        String norm = normalize(body);
        if (norm.length() <= 24) {
            return norm;
        }
        return norm.substring(0, 24);
    }
}
