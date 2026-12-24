package com.smsshield.core.state;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Reusable sliding-window and token-bucket primitives for {@code shield-core}.
 */
public final class SlidingWindow {
    private SlidingWindow() {
    }

    public static final class SenderEvent {
        public final String sender;
        public final long timeMs;

        public SenderEvent(String sender, long timeMs) {
            this.sender = sender;
            this.timeMs = timeMs;
        }
    }

    public static final class TokenBucket {
        private final double capacity;
        private final double refillPerMs;
        private double tokens;
        private long lastMs;

        public TokenBucket(double capacity, double refillPerSecond, long nowMs) {
            this.capacity = capacity;
            this.refillPerMs = refillPerSecond / 1000.0;
            this.tokens = capacity;
            this.lastMs = nowMs;
        }

        public boolean tryConsume(long nowMs, double amount) {
            long elapsed = Math.max(0L, nowMs - lastMs);
            tokens = Math.min(capacity, tokens + elapsed * refillPerMs);
            lastMs = nowMs;
            if (tokens >= amount) {
                tokens -= amount;
                return true;
            }
            return false;
        }
    }

    public static void pushTime(Deque<Long> queue, long nowMs, long windowMs) {
        trim(queue, nowMs, windowMs);
        queue.addLast(nowMs);
    }

    public static void trim(Deque<Long> queue, long nowMs, long windowMs) {
        while (!queue.isEmpty() && nowMs - queue.peekFirst() > windowMs) {
            queue.removeFirst();
        }
    }

    public static int countRecent(Deque<Long> queue, long nowMs, long windowMs) {
        trim(queue, nowMs, windowMs);
        return queue.size();
    }

    public static void trimSenderEvents(Deque<SenderEvent> queue, long nowMs, long windowMs) {
        while (!queue.isEmpty() && nowMs - queue.peekFirst().timeMs > windowMs) {
            queue.removeFirst();
        }
    }
}
