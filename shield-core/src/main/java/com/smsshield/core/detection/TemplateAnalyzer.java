package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.normalization.MessageNormalizer;
import com.smsshield.core.normalization.TemplateHasher;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Tracks exact template reuse, distinct sender counts per OTP template group,
 * and bounded near-template Jaccard similarity.
 */
public final class TemplateAnalyzer {
    private static final int MAX_RECENT_CANONICAL_TEMPLATES = 50;

    private static final class CanonicalSample {
        final String canonicalText;
        final long timeMs;

        CanonicalSample(String canonicalText, long timeMs) {
            this.canonicalText = canonicalText;
            this.timeMs = timeMs;
        }
    }

    private final Map<String, Deque<Long>> template120 = new HashMap<>();
    private final Map<String, Deque<SlidingWindow.SenderEvent>> templateSender120 = new HashMap<>();
    private final Deque<CanonicalSample> recentCanonical120 = new ArrayDeque<>();

    public void record(String otpGroupKey, String sender, long nowMs, DetectionConfig config) {
        record(otpGroupKey, sender, "", nowMs, config);
    }

    public void record(String otpGroupKey, String sender, String rawBody, long nowMs, DetectionConfig config) {
        SlidingWindow.pushTime(
            template120.computeIfAbsent(otpGroupKey, k -> new ArrayDeque<>()),
            nowMs,
            config.window120sMs
        );
        Deque<SlidingWindow.SenderEvent> senderQueue =
            templateSender120.computeIfAbsent(otpGroupKey, k -> new ArrayDeque<>());
        SlidingWindow.trimSenderEvents(senderQueue, nowMs, config.window120sMs);
        senderQueue.addLast(new SlidingWindow.SenderEvent(sender, nowMs));

        if (rawBody != null && !rawBody.isEmpty()) {
            String canonical = MessageNormalizer.canonicalTemplateText(rawBody);
            if (!"empty".equals(canonical)) {
                trimCanonical(nowMs, config.window120sMs);
                if (recentCanonical120.size() >= MAX_RECENT_CANONICAL_TEMPLATES) {
                    recentCanonical120.removeFirst();
                }
                recentCanonical120.addLast(new CanonicalSample(canonical, nowMs));
            }
        }

        trimMaps(nowMs, config.window120sMs);
    }

    public int nearTemplateCount(String rawBody, long nowMs, DetectionConfig config) {
        trimCanonical(nowMs, config.window120sMs);
        String target = MessageNormalizer.canonicalTemplateText(rawBody);
        if ("empty".equals(target)) {
            return 0;
        }
        int matches = 0;
        for (CanonicalSample sample : recentCanonical120) {
            if (TemplateHasher.jaccardSimilarity(target, sample.canonicalText) >= config.nearTemplateJaccardThreshold) {
                matches++;
            }
        }
        return matches;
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
        recentCanonical120.clear();
    }

    private void trimCanonical(long nowMs, long windowMs) {
        while (!recentCanonical120.isEmpty() && nowMs - recentCanonical120.peekFirst().timeMs > windowMs) {
            recentCanonical120.removeFirst();
        }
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
