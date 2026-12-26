package com.smsshield.core.detection;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tracks short (60s), medium (120s), and long (300s) rate windows,
 * interarrival timings, burst acceleration, and unknown-sender token buckets.
 */
public final class BurstDetector {
    static final int MAX_UNKNOWN_BUCKETS = 256;

    private final Deque<Long> global60 = new ArrayDeque<>();
    private final Deque<Long> global120 = new ArrayDeque<>();
    private final Deque<Long> global300 = new ArrayDeque<>();
    private final Map<String, Deque<Long>> cluster60 = new HashMap<>();
    private final Map<String, Deque<Long>> cluster120 = new HashMap<>();
    private final Map<String, SlidingWindow.TokenBucket> unknownSenderBuckets =
        new LinkedHashMap<String, SlidingWindow.TokenBucket>(MAX_UNKNOWN_BUCKETS, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, SlidingWindow.TokenBucket> eldest) {
                return size() > MAX_UNKNOWN_BUCKETS;
            }
        };

    public void record(String cluster, long nowMs, DetectionConfig config) {
        SlidingWindow.pushTime(global60, nowMs, config.window60sMs);
        SlidingWindow.pushTime(global120, nowMs, config.window120sMs);
        SlidingWindow.pushTime(global300, nowMs, config.window300sMs);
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

    public int globalCount300() {
        return global300.size();
    }

    public int clusterCount120(String cluster) {
        Deque<Long> q = cluster120.get(cluster);
        return q == null ? 0 : q.size();
    }

    public long minInterarrivalMs() {
        if (global120.size() < 2) {
            return Long.MAX_VALUE;
        }
        long minDelta = Long.MAX_VALUE;
        long prev = -1L;
        for (Long ts : global120) {
            if (prev >= 0L) {
                long delta = Math.max(0L, ts - prev);
                if (delta < minDelta) {
                    minDelta = delta;
                }
            }
            prev = ts;
        }
        return minDelta;
    }

    public double burstAcceleration(long nowMs) {
        int recent30s = 0;
        int prior90s = 0;
        for (Long ts : global120) {
            long age = nowMs - ts;
            if (age <= 30_000L) {
                recent30s++;
            } else if (age <= 120_000L) {
                prior90s++;
            }
        }
        double recentRatePerMin = recent30s * 2.0d;
        double priorRatePerMin = prior90s / 1.5d;
        if (priorRatePerMin <= 0.0d) {
            return recentRatePerMin;
        }
        return recentRatePerMin / priorRatePerMin;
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
        global300.clear();
        cluster60.clear();
        cluster120.clear();
        unknownSenderBuckets.clear();
    }

    public int unknownSenderBucketCount() {
        return unknownSenderBuckets.size();
    }

    private static void cleanupQueueMap(Map<String, Deque<Long>> map, long nowMs, long windowMs) {
        Iterator<Map.Entry<String, Deque<Long>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Deque<Long>> entry = it.next();
            SlidingWindow.trim(entry.getValue(), nowMs, windowMs);
            if (entry.getValue().isEmpty()) {
                it.remove();
            }
        }
    }
}
