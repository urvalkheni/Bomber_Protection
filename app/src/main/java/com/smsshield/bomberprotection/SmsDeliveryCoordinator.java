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

    public static void handleIncomingSms(Context context, String sender, String body,
                                         String simContext, int subId, long receivedAtMs) {
        long journalId = recordPending(context, sender, body, simContext, subId, receivedAtMs);

        ShieldEngine.Decision decision;
        try {
            decision = ShieldEngine.evaluate(context, sender, body, simContext, receivedAtMs);
        } catch (Throwable t) {
            deliverFailOpen(context, sender, body, receivedAtMs, subId, "engine_error_fail_open", journalId);
            return;
        }

        if (decision.shouldSuppressDelivery()) {
            SuppressedNotificationRegistry.recordSuppressed(sender, body, receivedAtMs);
            SmsNotificationSuppressor.suppress(context);
            updateJournalStatus(context, journalId, "SUPPRESSED", receivedAtMs);
            safeLog(
                context,
                sender,
                body,
                decision.action.name(),
                decision.reason,
                decision.escalation.name(),
                decision.cluster,
                decision.messageHash,
                decision.campaignId
            );
            if (isOtpMessage(body)) {
                OtpFilterNotifier.notifyFilteredOtp(context);
            }
            return;
        }

        boolean inserted = SmsInboxWriter.insertIfNotDuplicate(context, sender, body, receivedAtMs, subId);
        if (inserted) {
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
        updateJournalStatus(context, journalId, "DELIVERED", System.currentTimeMillis());
        safeLog(
            context,
            sender,
            body,
            decision.action.name(),
            inserted ? decision.reason : "duplicate_skipped",
            decision.escalation.name(),
            decision.cluster,
            decision.messageHash,
            decision.campaignId
        );
    }

    public static void deliverFailOpen(Context context, String sender, String body,
                                       long receivedAtMs, int subId, String reason) {
        long journalId = recordPending(context, sender, body, "sim_unknown", subId, receivedAtMs);
        deliverFailOpen(context, sender, body, receivedAtMs, subId, reason, journalId);
    }

    private static void deliverFailOpen(Context context, String sender, String body,
                                        long receivedAtMs, int subId, String reason, long journalId) {
        boolean inserted = SmsInboxWriter.insertIfNotDuplicate(context, sender, body, receivedAtMs, subId);
        if (inserted) {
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
        updateJournalStatus(context, journalId, "FAILED_OPEN", System.currentTimeMillis());
        safeLog(
            context,
            sender,
            body,
            ShieldEngine.Action.ALLOW.name(),
            reason,
            ShieldEngine.getCurrentEscalation().name(),
            "UNKNOWN",
            "",
            ""
        );
    }

    /**
     * Idempotent reconciliation for interrupted {@code PENDING} delivery records.
     */
    public static int reconcilePendingDeliveries(Context context, long nowMs) {
        int reconciled = 0;
        try {
            DeliveryRecordDao dao = ShieldDatabase.get(context).deliveryRecordDao();
            List<DeliveryRecordEntity> pending = dao.pendingOlderThan(nowMs - RECONCILE_AGE_MS);
            for (DeliveryRecordEntity record : pending) {
                boolean alreadyInInbox = SmsInboxWriter.existsInInbox(
                    context, record.sender, record.body, record.createdAtMs - 10_000L
                );
                if (!alreadyInInbox) {
                    boolean inserted = SmsInboxWriter.insertIfNotDuplicate(
                        context, record.sender, record.body, record.createdAtMs, record.subId
                    );
                    if (inserted) {
                        IncomingSmsNotifier.notifyIncomingSms(context, record.sender, record.body);
                    }
                }
                dao.updateStatus(record.id, "DELIVERED", nowMs);
                reconciled++;
            }
        } catch (Throwable ignored) {
        }
        return reconciled;
    }

    private static long recordPending(Context context, String sender, String body,
                                      String simContext, int subId, long createdAtMs) {
        try {
            DeliveryRecordDao dao = ShieldDatabase.get(context).deliveryRecordDao();
            DeliveryRecordEntity entity = new DeliveryRecordEntity();
            entity.sender = sender == null ? "" : sender.trim();
            entity.body = body == null ? "" : body;
            entity.simContext = simContext == null ? "sim_unknown" : simContext;
            entity.subId = subId;
            entity.dedupKey = entity.sender + "|" + entity.body.hashCode();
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

    private static void safeLog(Context context, String sender, String body, String action,
                                String reason, String escalation, String cluster,
                                String messageHash, String campaignId) {
        try {
            AttackLogStore.addLog(
                context,
                sender,
                body,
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
