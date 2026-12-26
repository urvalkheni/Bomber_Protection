package com.smsshield.bomberprotection;

import android.content.Context;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Coordinates SMS evaluation, durable delivery journaling, fail-open inbox persistence,
 * notifications, and forensic logging off the main thread.
 */
public final class SmsDeliveryCoordinator {
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b\\d{4,8}\\b");
    private static final int MAX_DELIVERY_RECORDS = 500;
    private static final long RECONCILE_AGE_MS = 5_000L;

    private SmsDeliveryCoordinator() {
    }

    public static synchronized void handleIncomingSms(Context context, String sender, String body,
                                         String simContext, int subId, long receivedAtMs) {
        handleIncomingSms(context, sender, body, simContext, subId, receivedAtMs, receivedAtMs);
    }

    public static synchronized void handleIncomingSms(Context context, String sender, String body,
                                         String simContext, int subId, long receivedAtMs,
                                         long smsTimestampMs) {
        long inboxTimestampMs = smsTimestampMs > 0L ? smsTimestampMs : receivedAtMs;
        long journalId = recordPending(context, sender, body, simContext, subId, inboxTimestampMs);

        ShieldEngine.Decision decision;
        try {
            decision = ShieldEngine.evaluate(context, sender, body, simContext, receivedAtMs);
        } catch (Throwable t) {
            deliverFailOpen(context, sender, body, simContext, receivedAtMs, subId,
                "engine_error_fail_open", inboxTimestampMs, journalId);
            return;
        }

        if (decision.shouldSuppressDelivery()) {
            if (!persistSuppressed(context, sender, body, decision, journalId, receivedAtMs)) {
                deliverFailOpen(context, sender, body, simContext, receivedAtMs, subId,
                    "quarantine_storage_unavailable", inboxTimestampMs, journalId);
                return;
            }
            SuppressedNotificationRegistry.recordSuppressed(sender, body, receivedAtMs);
            SmsNotificationSuppressor.suppress(context);
            if (isOtpMessage(body)) {
                OtpFilterNotifier.notifyFilteredOtp(context);
            }
            return;
        }

        SmsInboxWriter.WriteResult result = SmsInboxWriter.write(context, sender, body, inboxTimestampMs, subId);
        if (result != SmsInboxWriter.WriteResult.FAILED) {
            updateJournalStatus(context, journalId, "DELIVERED", System.currentTimeMillis());
        }
        if (result == SmsInboxWriter.WriteResult.FAILED && journalId <= 0L) {
            IncomingSmsNotifier.notifyDeliveryUnavailable(context);
        }
        if (result == SmsInboxWriter.WriteResult.INSERTED) {
            if (decision.criticalAlert && SettingsStore.isFraudAlertEnabled(context)) {
                FraudAlertNotifier.notifyCriticalAlert(
                    context,
                    sender,
                    decision.criticalCategory,
                    decision.panicMode,
                    decision.criticalSuspiciousUrl,
                    receivedAtMs
                );
            } else {
                IncomingSmsNotifier.notifyIncomingSms(context, sender, body);
            }
        }
        String deliveryReason = switch (result) {
            case INSERTED -> decision.reason;
            case ALREADY_PRESENT -> "duplicate_skipped";
            case FAILED -> journalId > 0L ? "inbox_write_pending" : "inbox_write_unrecoverable";
        };
        safeLog(
            context,
            sender,
            decision.action.name(),
            deliveryReason,
            decision.escalation.name(),
            decision.cluster,
            decision.messageHash,
            decision.campaignId
        );
    }

    public static synchronized void deliverFailOpen(Context context, String sender, String body,
                                       long receivedAtMs, int subId, String reason) {
        deliverFailOpen(context, sender, body, "sim_unknown", receivedAtMs, subId, reason, receivedAtMs);
    }

    public static synchronized void deliverFailOpen(Context context, String sender, String body,
                                       String simContext, long receivedAtMs, int subId,
                                       String reason, long smsTimestampMs) {
        long inboxTimestampMs = smsTimestampMs > 0L ? smsTimestampMs : receivedAtMs;
        long journalId = recordPending(context, sender, body, simContext, subId, inboxTimestampMs);
        deliverFailOpen(context, sender, body, simContext, receivedAtMs, subId, reason, inboxTimestampMs, journalId);
    }

    private static void deliverFailOpen(Context context, String sender, String body,
                                        String simContext, long receivedAtMs, int subId,
                                        String reason, long inboxTimestampMs, long journalId) {
        SmsInboxWriter.WriteResult result = SmsInboxWriter.write(context, sender, body, inboxTimestampMs, subId);
        if (result != SmsInboxWriter.WriteResult.FAILED) {
            updateJournalStatus(context, journalId, "FAILED_OPEN", System.currentTimeMillis());
        }
        if (result == SmsInboxWriter.WriteResult.FAILED && journalId <= 0L) {
            IncomingSmsNotifier.notifyDeliveryUnavailable(context);
        }
        if (result == SmsInboxWriter.WriteResult.INSERTED) {
            IncomingSmsNotifier.notifyIncomingSms(context, sender, body);
        }
        String deliveryReason = result != SmsInboxWriter.WriteResult.FAILED ? reason
            : journalId > 0L ? "fail_open_inbox_write_pending" : "inbox_write_unrecoverable";
        safeLog(
            context,
            sender,
            ShieldEngine.Action.ALLOW.name(),
            deliveryReason,
            ShieldEngine.getCurrentEscalation().name(),
            "UNKNOWN",
            "",
            ""
        );
    }

    /**
     * Idempotent reconciliation for interrupted {@code PENDING} delivery records.
     */
    public static synchronized int reconcilePendingDeliveries(Context context, long nowMs) {
        int reconciled = 0;
        try {
            DeliveryRecordDao dao = ShieldDatabase.get(context).deliveryRecordDao();
            List<DeliveryRecordEntity> pending = dao.pendingOlderThan(nowMs - RECONCILE_AGE_MS);
            for (DeliveryRecordEntity record : pending) {
                String body;
                try {
                    body = QuarantineCrypto.decrypt(QuarantineCrypto.RecordType.DELIVERY_JOURNAL,
                        record.sender, record.createdAtMs, record.body);
                } catch (IllegalStateException unavailable) {
                    continue;
                }
                SmsInboxWriter.WriteResult result = SmsInboxWriter.write(
                    context, record.sender, body, record.createdAtMs, record.subId
                );
                if (result == SmsInboxWriter.WriteResult.FAILED) {
                    continue;
                }
                dao.updateStatus(record.id, "DELIVERED", nowMs);
                reconciled++;
                if (result == SmsInboxWriter.WriteResult.INSERTED) {
                    IncomingSmsNotifier.notifyIncomingSms(context, record.sender, body);
                }
            }
        } catch (Throwable ignored) {
        }
        return reconciled;
    }

    private static boolean persistSuppressed(Context context, String sender, String body,
                                             ShieldEngine.Decision decision, long journalId, long nowMs) {
        try {
            ShieldDatabase db = ShieldDatabase.get(context);
            db.runInTransaction(() -> {
                AttackLogStore.addLog(context, sender, body, decision.action.name(), decision.reason,
                    decision.escalation.name(), decision.cluster, decision.messageHash, decision.campaignId);
                if (journalId > 0L) {
                    db.deliveryRecordDao().updateStatus(journalId, "SUPPRESSED", nowMs);
                }
            });
            return true;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    private static long recordPending(Context context, String sender, String body,
                                      String simContext, int subId, long createdAtMs) {
        try {
            DeliveryRecordDao dao = ShieldDatabase.get(context).deliveryRecordDao();
            DeliveryRecordEntity entity = new DeliveryRecordEntity();
            entity.sender = sender == null ? "" : sender.trim();
            entity.body = QuarantineCrypto.encrypt(
                QuarantineCrypto.RecordType.DELIVERY_JOURNAL, entity.sender, createdAtMs, body);
            entity.simContext = simContext == null ? "sim_unknown" : simContext;
            entity.subId = subId;
            entity.status = "PENDING";
            entity.createdAtMs = createdAtMs;
            entity.updatedAtMs = createdAtMs;
            long id = dao.insert(entity);
            dao.trimTo(MAX_DELIVERY_RECORDS);
            return id;
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    private static void updateJournalStatus(Context context, long id, String status, long updatedAtMs) {
        if (id <= 0L) {
            return;
        }
        try {
            ShieldDatabase.get(context).deliveryRecordDao().updateStatus(id, status, updatedAtMs);
        } catch (Throwable ignored) {
        }
    }

    private static void safeLog(Context context, String sender, String action,
                                String reason, String escalation, String cluster,
                                String messageHash, String campaignId) {
        try {
            AttackLogStore.addLog(
                context,
                sender,
                "",
                action,
                reason,
                escalation,
                cluster,
                messageHash,
                campaignId
            );
        } catch (Throwable ignored) {
            // Never fail SMS delivery if local Room storage is full or unavailable.
        }
    }

    private static boolean isOtpMessage(String body) {
        return body != null && !body.isEmpty() && OTP_PATTERN.matcher(body).find();
    }
}
