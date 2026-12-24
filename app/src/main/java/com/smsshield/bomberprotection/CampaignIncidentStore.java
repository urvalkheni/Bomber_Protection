package com.smsshield.bomberprotection;

import android.content.Context;

import com.smsshield.core.forensics.CampaignIncidentTracker;
import com.smsshield.core.forensics.CampaignIncidentTracker.IncidentRecord;
import com.smsshield.core.forensics.SensitiveDataRedactor;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.normalization.TemplateHasher;

import org.json.JSONArray;
import org.json.JSONException;

final class CampaignIncidentStore {
    private CampaignIncidentStore() {}

    static void record(Context context, String sender, String sim, ShieldDecision decision, long nowMs) {
        if (decision.messageHash.isEmpty()) {
            return;
        }
        boolean attackSuppression = decision.shouldSuppressDelivery()
            && (decision.escalation == ShieldDecision.EscalationLevel.ATTACK
                || decision.escalation == ShieldDecision.EscalationLevel.LOCKDOWN);
        boolean recovering = decision.escalation == ShieldDecision.EscalationLevel.RECOVERY;
        if (!attackSuppression && !recovering) {
            return;
        }

        String simContext = TemplateHasher.sanitizeSimContext(sim);
        String id = simContext + ":" + decision.messageHash;
        ShieldDatabase db = ShieldDatabase.get(context);
        db.runInTransaction(() -> {
            ProtectionIncidentDao dao = db.protectionIncidentDao();
            closeIdle(dao, nowMs);
            ProtectionIncidentEntity previous = dao.byId(id);
            if (!attackSuppression && (previous == null || "CLOSED".equals(previous.status))) {
                return;
            }
            CampaignIncidentTracker tracker = new CampaignIncidentTracker();
            if (previous != null) {
                tracker.restore(fromEntity(previous));
            }
            String senderKey = sender == null || sender.trim().isEmpty() ? "" : SensitiveDataRedactor.sha256Hex(sender);
            IncidentRecord record = tracker.recordEvent(
                id, decision.messageHash, senderKey, decision.cluster, simContext, decision, nowMs
            );
            dao.upsert(toEntity(record));
        });
    }

    static void closeIdle(ProtectionIncidentDao dao, long nowMs) {
        dao.closeIdle(nowMs - CampaignIncidentTracker.INCIDENT_IDLE_CLOSE_MS, nowMs);
    }

    private static IncidentRecord fromEntity(ProtectionIncidentEntity row) {
        IncidentRecord record = new IncidentRecord(
            row.incidentId, row.templateHash, row.topCluster, row.configVersion, row.startedAtMs
        );
        record.lastSeenMs = row.lastSeenMs;
        record.peakAtMs = row.peakAtMs;
        record.recoveredAtMs = row.recoveredAtMs;
        record.closedAtMs = row.closedAtMs;
        record.messageCount = row.messageCount;
        record.suppressedCount = row.suppressedCount;
        record.recurrenceCount = row.recurrenceCount;
        record.peakEscalation = ShieldDecision.EscalationLevel.valueOf(row.peakEscalation);
        record.status = CampaignIncidentTracker.Status.valueOf(row.status);
        try {
            JSONArray keys = new JSONArray(row.senderKeysJson);
            for (int i = 0; i < keys.length(); i++) {
                record.uniqueSenders.add(keys.getString(i));
            }
        } catch (JSONException ignored) {
            // Keep the durable counters and lifecycle if the optional sender list is damaged.
        }
        return record;
    }

    private static ProtectionIncidentEntity toEntity(IncidentRecord record) {
        ProtectionIncidentEntity row = new ProtectionIncidentEntity();
        row.incidentId = record.incidentKey;
        row.templateHash = record.messageHash;
        row.topCluster = record.topCluster;
        row.configVersion = record.configVersion;
        row.status = record.status.name();
        row.peakEscalation = record.peakEscalation.name();
        row.startedAtMs = record.startedAtMs;
        row.lastSeenMs = record.lastSeenMs;
        row.peakAtMs = record.peakAtMs;
        row.recoveredAtMs = record.recoveredAtMs;
        row.closedAtMs = record.closedAtMs;
        row.messageCount = record.messageCount;
        row.suppressedCount = record.suppressedCount;
        row.recurrenceCount = record.recurrenceCount;
        row.uniqueSenderCount = record.uniqueSenders.size();
        row.senderKeysJson = new JSONArray(record.uniqueSenders).toString();
        return row;
    }
}
