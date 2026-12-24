package com.smsshield.core.forensics;

import com.smsshield.core.model.ShieldDecision;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Groups related SMS flood events into coherent campaign incidents with
 * lifecycle timestamps (start, peak, recovery, closure) and recurrence tracking.
 */
public final class CampaignIncidentTracker {
    private static final int MAX_INCIDENTS = 100;
    public static final long INCIDENT_IDLE_CLOSE_MS = 10L * 60_000L;
    private static final int MAX_UNIQUE_SENDERS = 200;

    public enum Status {
        ACTIVE,
        RECOVERING,
        CLOSED
    }

    public static final class IncidentRecord {
        public final String incidentKey;
        public final String messageHash;
        public final String topCluster;
        public final String configVersion;
        public final long startedAtMs;
        public long lastSeenMs;
        public long peakAtMs;
        public long recoveredAtMs;
        public long closedAtMs;
        public int messageCount;
        public int suppressedCount;
        public int recurrenceCount;
        public ShieldDecision.EscalationLevel peakEscalation;
        public Status status;
        public final Set<String> uniqueSenders = new HashSet<>();
        public final Set<String> simContexts = new HashSet<>();

        public IncidentRecord(String incidentKey, String messageHash, String topCluster,
                              String configVersion, long startedAtMs) {
            this.incidentKey = incidentKey;
            this.messageHash = messageHash;
            this.topCluster = topCluster;
            this.configVersion = configVersion;
            this.startedAtMs = startedAtMs;
            this.lastSeenMs = startedAtMs;
            this.peakAtMs = startedAtMs;
            this.peakEscalation = ShieldDecision.EscalationLevel.NORMAL;
            this.status = Status.ACTIVE;
        }
    }

    private final Map<String, IncidentRecord> incidents = new LinkedHashMap<String, IncidentRecord>(MAX_INCIDENTS, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, IncidentRecord> eldest) {
            return size() > MAX_INCIDENTS;
        }
    };

    public synchronized IncidentRecord recordEvent(String messageHash, String sender, String cluster,
                                                   String simContext, ShieldDecision decision, long nowMs) {
        String key = (messageHash == null || messageHash.isEmpty()) ? "unknown" : messageHash;
        return recordEvent(key, key, sender, cluster, simContext, decision, nowMs);
    }

    public synchronized IncidentRecord recordEvent(String key, String messageHash, String sender, String cluster,
                                                   String simContext, ShieldDecision decision, long nowMs) {
        IncidentRecord record = incidents.get(key);
        if (record == null) {
            record = new IncidentRecord(key, messageHash, cluster, decision.configVersion, nowMs);
            incidents.put(key, record);
        } else if (record.status == Status.CLOSED) {
            record.recurrenceCount += 1;
            record.status = Status.ACTIVE;
            record.closedAtMs = 0L;
        }

        record.lastSeenMs = nowMs;
        record.messageCount += 1;
        if (decision.shouldSuppressDelivery()) {
            record.suppressedCount += 1;
        }
        if (sender != null && !sender.isEmpty() && record.uniqueSenders.size() < MAX_UNIQUE_SENDERS) {
            record.uniqueSenders.add(sender);
        }
        if (simContext != null && !simContext.isEmpty()) {
            record.simContexts.add(simContext);
        }
        if (decision.escalation != ShieldDecision.EscalationLevel.RECOVERY
            && decision.escalation.ordinal() >= record.peakEscalation.ordinal()) {
            record.peakEscalation = decision.escalation;
            record.peakAtMs = nowMs;
        }
        if (decision.escalation == ShieldDecision.EscalationLevel.RECOVERY) {
            record.status = Status.RECOVERING;
            record.recoveredAtMs = nowMs;
        } else if (decision.escalation == ShieldDecision.EscalationLevel.ATTACK
            || decision.escalation == ShieldDecision.EscalationLevel.LOCKDOWN) {
            record.status = Status.ACTIVE;
        }
        return record;
    }

    public synchronized void restore(IncidentRecord record) {
        incidents.put(record.incidentKey, record);
    }

    public synchronized void closeIdleIncidents(long nowMs) {
        for (IncidentRecord record : incidents.values()) {
            if (record.status != Status.CLOSED && (nowMs - record.lastSeenMs) >= INCIDENT_IDLE_CLOSE_MS) {
                record.status = Status.CLOSED;
                record.closedAtMs = nowMs;
            }
        }
    }

    public synchronized List<IncidentRecord> listIncidents() {
        return new ArrayList<>(incidents.values());
    }

    public synchronized void reset() {
        incidents.clear();
    }
}
