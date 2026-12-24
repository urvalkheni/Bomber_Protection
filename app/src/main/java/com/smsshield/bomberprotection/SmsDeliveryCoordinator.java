package com.smsshield.bomberprotection;

import android.content.Context;

import java.util.regex.Pattern;

/**
 * Coordinates SMS evaluation, fail-open inbox persistence, notifications,
 * and forensic logging off the main thread.
 */
public final class SmsDeliveryCoordinator {
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b\\d{4,8}\\b");

    private SmsDeliveryCoordinator() {
    }

    public static void handleIncomingSms(Context context, String sender, String body,
                                         String simContext, int subId, long receivedAtMs) {
        ShieldEngine.Decision decision;
        try {
            decision = ShieldEngine.evaluate(context, sender, body, simContext, receivedAtMs);
        } catch (Throwable t) {
            deliverFailOpen(context, sender, body, receivedAtMs, subId, "engine_error_fail_open");
            return;
        }

        if (decision.shouldSuppressDelivery()) {
            SuppressedNotificationRegistry.recordSuppressed(sender, body, receivedAtMs);
            SmsNotificationSuppressor.suppress(context);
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
            IncomingSmsNotifier.notifyIncomingSms(context, sender, body);
        }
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
        boolean inserted = SmsInboxWriter.insertIfNotDuplicate(context, sender, body, receivedAtMs, subId);
        if (inserted) {
            IncomingSmsNotifier.notifyIncomingSms(context, sender, body);
        }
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
