package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Tracks global and per-cluster sliding message-rate windows and unknown-sender token buckets.
 */
public final class BurstDetector {
    private final Deque<Long> global60 = new ArrayDeque<>();
    private final Deque<Long> global120 = new ArrayDeque<>();
    private final Map<String, Deque<Long>> cluster60 = new HashMap<>();
    private final Map<String, Deque<Long>> cluster120 = new HashMap<>();
    private final Map<String, SlidingWindow.TokenBucket> unknownSenderBuckets = new HashMap<>();

    public void record(String cluster, long nowMs, DetectionConfig config) {
        SlidingWindow.pushTime(global60, nowMs, config.window60sMs);
        SlidingWindow.pushTime(global120, nowMs, config.window120sMs);
        SlidingWindow.pushTime(cluster60.computeIfAbsent(cluster, k -> new ArrayDeque<>()), nowMs, config.window60sMs);
        SlidingWindow.pushTime(cluster120.computeIfAbsent(cluster, k -> new ArrayDeque<>()), nowMs, config.window120sMs);
        cleanupQueueMap(cluster60, nowMs, config.window60sMs);
        cleanupQueueMap(cluster120, nowMs, config.window120sMs);
    }

    public int globalCount60() {
        return global60.size();
    }

    public int globalCount120() {
        return global120.size();
    }

    public int clusterCount120(String cluster) {
        Deque<Long> q = cluster120.get(cluster);
        return q == null ? 0 : q.size();
    }

    public boolean consumeUnknownToken(String sender, long nowMs) {
        String key = sender == null || sender.isEmpty() ? "UNKNOWN" : sender;
        SlidingWindow.TokenBucket bucket = unknownSenderBuckets.get(key);
        if (bucket == null) {
            bucket = new SlidingWindow.TokenBucket(4.0d, 0.25d, nowMs);
            unknownSenderBuckets.put(key, bucket);
        }
        return bucket.tryConsume(nowMs, 1.0d);
    }

    public void reset() {
        global60.clear();
        global120.clear();
        cluster60.clear();
        cluster120.clear();
        unknownSenderBuckets.clear();
    }

    private static void cleanupQueueMap(Map<String, Deque<Long>> map, long nowMs, long windowMs) {
        ArrayList<String> empty = new ArrayList<>();
        for (Map.Entry<String, Deque<Long>> entry : map.entrySet()) {
            SlidingWindow.trim(entry.getValue(), nowMs, windowMs);
            if (entry.getValue().isEmpty()) {
                empty.add(entry.getKey());
            }
        }
        for (String key : empty) {
            map.remove(key);
        }
    }
}
