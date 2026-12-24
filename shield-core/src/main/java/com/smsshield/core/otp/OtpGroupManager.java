package com.smsshield.core.otp;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.state.EngineStateSnapshot;
import com.smsshield.core.state.SlidingWindow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages active OTP template groups and per-service / campaign-lock allowances.
 */
public final class OtpGroupManager {
    public static final class OtpGroupState {
        public long lastSeenMs;
        public int seenCount;
        public int allowedCount;
        public int overrideCount;
        public int primaryScore;
        public long primarySelectedAtMs;
        public String primarySender;

        public OtpGroupState(long nowMs) {
            this.lastSeenMs = nowMs;
            this.seenCount = 0;
            this.allowedCount = 0;
            this.overrideCount = 0;
            this.primaryScore = Integer.MIN_VALUE;
            this.primarySelectedAtMs = 0L;
            this.primarySender = "";
        }
    }

    private final Map<String, OtpGroupState> otpGroups = new HashMap<>();
    private final Map<String, Deque<Long>> intentOtpAllowances120ByService = new HashMap<>();
    private final Deque<Long> allowedOtpGlobal120 = new ArrayDeque<>();
    private final Deque<Long> campaignLockAllowedOtp120 = new ArrayDeque<>();

    public OtpGroupState getOrCreateGroup(String otpGroupKey, long nowMs, DetectionConfig config) {
        trim(nowMs, config);
        OtpGroupState group = otpGroups.get(otpGroupKey);
        if (group == null) {
            group = new OtpGroupState(nowMs);
            otpGroups.put(otpGroupKey, group);
        }
        group.lastSeenMs = nowMs;
        group.seenCount += 1;
        return group;
    }

    public int usedIntentAllowance(String serviceIdentity, long nowMs, DetectionConfig config) {
        Deque<Long> queue = intentOtpAllowances120ByService.computeIfAbsent(serviceIdentity, k -> new ArrayDeque<>());
        return SlidingWindow.countRecent(queue, nowMs, config.otpSelectionWindowMs);
    }

    public int usedCampaignAllowance(long nowMs, DetectionConfig config) {
        return SlidingWindow.countRecent(campaignLockAllowedOtp120, nowMs, config.otpSelectionWindowMs);
    }

    public void registerAllowedOtp(boolean fromIntentWindow, boolean fromCampaignLock,
                                   String serviceIdentity, long nowMs, DetectionConfig config) {
        allowedOtpGlobal120.addLast(nowMs);
        SlidingWindow.trim(allowedOtpGlobal120, nowMs, config.otpSelectionWindowMs);

        if (fromIntentWindow) {
            Deque<Long> queue = intentOtpAllowances120ByService.computeIfAbsent(serviceIdentity, k -> new ArrayDeque<>());
            queue.addLast(nowMs);
            SlidingWindow.trim(queue, nowMs, config.otpSelectionWindowMs);
        }

        if (fromCampaignLock) {
            campaignLockAllowedOtp120.addLast(nowMs);
            SlidingWindow.trim(campaignLockAllowedOtp120, nowMs, config.otpSelectionWindowMs);
        }
    }

    public List<EngineStateSnapshot.OtpGroupRecord> exportGroups(long nowMs, DetectionConfig config) {
        trim(nowMs, config);
        List<EngineStateSnapshot.OtpGroupRecord> out = new ArrayList<>();
        for (Map.Entry<String, OtpGroupState> entry : otpGroups.entrySet()) {
            OtpGroupState state = entry.getValue();
            out.add(new EngineStateSnapshot.OtpGroupRecord(
                entry.getKey(),
                state.lastSeenMs,
                state.seenCount,
                state.allowedCount,
                state.overrideCount,
                state.primaryScore,
                state.primarySelectedAtMs,
                state.primarySender
            ));
        }
        return out;
    }

    public void restoreGroups(List<EngineStateSnapshot.OtpGroupRecord> records, long nowMs, DetectionConfig config) {
        otpGroups.clear();
        if (records == null) {
            return;
        }
        for (EngineStateSnapshot.OtpGroupRecord record : records) {
            if (record == null || record.otpGroupKey.isEmpty()) {
                continue;
            }
            if (nowMs - record.lastSeenMs > config.otpSelectionWindowMs) {
                continue;
            }
            OtpGroupState state = new OtpGroupState(record.lastSeenMs);
            state.seenCount = record.seenCount;
            state.allowedCount = record.allowedCount;
            state.overrideCount = record.overrideCount;
            state.primaryScore = record.primaryScore;
            state.primarySelectedAtMs = record.primarySelectedAtMs;
            state.primarySender = record.primarySender;
            otpGroups.put(record.otpGroupKey, state);
        }
    }

    public void reset() {
        otpGroups.clear();
        intentOtpAllowances120ByService.clear();
        allowedOtpGlobal120.clear();
        campaignLockAllowedOtp120.clear();
    }

    private void trim(long nowMs, DetectionConfig config) {
        SlidingWindow.trim(allowedOtpGlobal120, nowMs, config.otpSelectionWindowMs);
        SlidingWindow.trim(campaignLockAllowedOtp120, nowMs, config.otpSelectionWindowMs);

        ArrayList<String> emptyIntent = new ArrayList<>();
        for (Map.Entry<String, Deque<Long>> entry : intentOtpAllowances120ByService.entrySet()) {
            SlidingWindow.trim(entry.getValue(), nowMs, config.otpSelectionWindowMs);
            if (entry.getValue().isEmpty()) {
                emptyIntent.add(entry.getKey());
            }
        }
        for (String key : emptyIntent) {
            intentOtpAllowances120ByService.remove(key);
        }

        ArrayList<String> expired = new ArrayList<>();
        for (Map.Entry<String, OtpGroupState> entry : otpGroups.entrySet()) {
            if (nowMs - entry.getValue().lastSeenMs > config.otpSelectionWindowMs) {
                expired.add(entry.getKey());
            }
        }
        for (String key : expired) {
            otpGroups.remove(key);
        }
    }
}
