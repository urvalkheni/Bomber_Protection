package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Computes Shannon sender entropy over the active 120s window.
 */
public final class EntropyAnalyzer {
    public static final class EntropySnapshot {
        public final int uniqueSenders;
        public final double entropyBits;
        public final int totalEvents;

        public EntropySnapshot(int uniqueSenders, double entropyBits, int totalEvents) {
            this.uniqueSenders = uniqueSenders;
            this.entropyBits = entropyBits;
            this.totalEvents = totalEvents;
        }
    }

    private final Deque<SlidingWindow.SenderEvent> senderEvents120 = new ArrayDeque<>();

    public void record(String sender, long nowMs, DetectionConfig config) {
        SlidingWindow.trimSenderEvents(senderEvents120, nowMs, config.window120sMs);
        senderEvents120.addLast(new SlidingWindow.SenderEvent(sender, nowMs));
    }

    public EntropySnapshot snapshot(long nowMs, DetectionConfig config) {
        SlidingWindow.trimSenderEvents(senderEvents120, nowMs, config.window120sMs);
        if (senderEvents120.isEmpty()) {
            return new EntropySnapshot(0, 0.0d, 0);
        }
        Map<String, Integer> frequencies = new HashMap<>();
        for (SlidingWindow.SenderEvent event : senderEvents120) {
            frequencies.put(event.sender, frequencies.getOrDefault(event.sender, 0) + 1);
        }
        double total = senderEvents120.size();
        double entropy = 0.0d;
        for (Integer count : frequencies.values()) {
            double p = count / total;
            entropy += -p * (Math.log(p) / Math.log(2));
        }
        return new EntropySnapshot(frequencies.size(), entropy, senderEvents120.size());
    }

    public Deque<SlidingWindow.SenderEvent> eventsView(long nowMs, DetectionConfig config) {
        SlidingWindow.trimSenderEvents(senderEvents120, nowMs, config.window120sMs);
        return senderEvents120;
    }

    public void reset() {
        senderEvents120.clear();
    }
}
