package com.smsshield.bomberprotection;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.telephony.SubscriptionManager;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * Default SMS delivery receiver ({@link Telephony.Sms.Intents#SMS_DELIVER_ACTION}).
 * Dispatches work off the main thread via {@code goAsync()} and a bounded fail-open executor.
 */
public class SmsReceiver extends BroadcastReceiver {
    private static final ThreadPoolExecutor SMS_EXECUTOR = AppExecutors.createBoundedSmsExecutor(
        (runnable, executor) -> {
            if (runnable instanceof SmsTask) {
                SmsTask task = (SmsTask) runnable;
                try {
                    SmsDeliveryCoordinator.deliverFailOpen(
                        task.appContext,
                        task.sender,
                        task.body,
                        task.receivedAtMs,
                        task.subId,
                        "receiver_queue_overflow_fail_open"
                    );
                } finally {
                    task.finishPending();
                }
            }
        }
    );

    private static final class SmsTask implements Runnable {
        final Context appContext;
        final String sender;
        final String body;
        final String simContext;
        final int subId;
        final long receivedAtMs;
        final PendingResult pendingResult;

        SmsTask(Context appContext, String sender, String body, String simContext,
                int subId, long receivedAtMs, PendingResult pendingResult) {
            this.appContext = appContext;
            this.sender = sender;
            this.body = body;
            this.simContext = simContext;
            this.subId = subId;
            this.receivedAtMs = receivedAtMs;
            this.pendingResult = pendingResult;
        }

        @Override
        public void run() {
            try {
                SmsDeliveryCoordinator.handleIncomingSms(
                    appContext,
                    sender,
                    body,
                    simContext,
                    subId,
                    receivedAtMs
                );
            } finally {
                finishPending();
            }
        }

        void finishPending() {
            if (pendingResult != null) {
                try {
                    pendingResult.finish();
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(intent.getAction())) {
            return;
        }

        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) {
            return;
        }

        String sender = messages[0].getOriginatingAddress();
        StringBuilder bodyBuilder = new StringBuilder();
        for (SmsMessage sms : messages) {
            if (sms != null && sms.getDisplayMessageBody() != null) {
                bodyBuilder.append(sms.getDisplayMessageBody());
            }
        }
        String body = bodyBuilder.toString();
        int subId = deriveSubId(intent);
        String simContext = deriveSimContext(intent, subId);
        long receivedAtMs = System.currentTimeMillis();

        Context appContext = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        SMS_EXECUTOR.execute(new SmsTask(
            appContext,
            sender,
            body,
            simContext,
            subId,
            receivedAtMs,
            pendingResult
        ));
    }

    private static int deriveSubId(Intent intent) {
        return firstValidExtra(
            intent,
            SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX,
            "subscription",
            "subId"
        );
    }

    private static String deriveSimContext(Intent intent, int subId) {
        if (intent == null) {
            return "sim_unknown";
        }

        int slot = firstValidExtra(
            intent,
            SubscriptionManager.EXTRA_SLOT_INDEX,
            "slot",
            "simSlot"
        );

        if (slot >= 0) {
            return "slot_" + slot;
        }
        if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && subId >= 0) {
            return "sub_" + subId;
        }
        return "sim_unknown";
    }

    private static int firstValidExtra(Intent intent, String... keys) {
        for (String key : keys) {
            if (key == null || key.isEmpty() || !intent.hasExtra(key)) {
                continue;
            }
            int value = intent.getIntExtra(key, Integer.MIN_VALUE);
            if (value != Integer.MIN_VALUE) {
                return value;
            }
        }
        return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    }
}
