package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Tracks template reuse and distinct sender counts per OTP template group.
 */
public final class TemplateAnalyzer {
    private final Map<String, Deque<Long>> template120 = new HashMap<>();
    private final Map<String, Deque<SlidingWindow.SenderEvent>> templateSender120 = new HashMap<>();

    public void record(String otpGroupKey, String sender, long nowMs, DetectionConfig config) {
        SlidingWindow.pushTime(
            template120.computeIfAbsent(otpGroupKey, k -> new ArrayDeque<>()),
            nowMs,
            config.window120sMs
        );
        Deque<SlidingWindow.SenderEvent> senderQueue =
            templateSender120.computeIfAbsent(otpGroupKey, k -> new ArrayDeque<>());
        SlidingWindow.trimSenderEvents(senderQueue, nowMs, config.window120sMs);
        senderQueue.addLast(new SlidingWindow.SenderEvent(sender, nowMs));

        trimMaps(nowMs, config.window120sMs);
    }

    public int templateCount120(String otpGroupKey) {
        Deque<Long> q = template120.get(otpGroupKey);
        return q == null ? 0 : q.size();
    }

    public int uniqueTemplateSenders(String otpGroupKey, long nowMs, DetectionConfig config) {
        Deque<SlidingWindow.SenderEvent> queue = templateSender120.get(otpGroupKey);
        if (queue == null) {
            return 0;
        }
        SlidingWindow.trimSenderEvents(queue, nowMs, config.window120sMs);
        Set<String> unique = new HashSet<>();
        for (SlidingWindow.SenderEvent event : queue) {
            unique.add(event.sender);
        }
        return unique.size();
    }

    public void reset() {
        template120.clear();
        templateSender120.clear();
    }

    private void trimMaps(long nowMs, long windowMs) {
        ArrayList<String> emptyTime = new ArrayList<>();
        for (Map.Entry<String, Deque<Long>> entry : template120.entrySet()) {
            SlidingWindow.trim(entry.getValue(), nowMs, windowMs);
            if (entry.getValue().isEmpty()) {
                emptyTime.add(entry.getKey());
            }
        }
        for (String key : emptyTime) {
            template120.remove(key);
        }

        ArrayList<String> emptySenders = new ArrayList<>();
        for (Map.Entry<String, Deque<SlidingWindow.SenderEvent>> entry : templateSender120.entrySet()) {
            SlidingWindow.trimSenderEvents(entry.getValue(), nowMs, windowMs);
            if (entry.getValue().isEmpty()) {
                emptySenders.add(entry.getKey());
            }
        }
        for (String key : emptySenders) {
            templateSender120.remove(key);
        }
    }
}
