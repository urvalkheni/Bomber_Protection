package com.smsshield.bomberprotection;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Locale;

/**
 * Scoped OEM notification suppression listener.
 * Cancels third-party/OEM SMS notifications ONLY when correlated with a
 * recently suppressed message in {@link SuppressedNotificationRegistry}.
 */
public class OemSmsNotificationListenerService extends NotificationListenerService {
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !SettingsStore.isShieldOn(this)) {
            return;
        }

        String packageName = sbn.getPackageName() == null ? "" : sbn.getPackageName().toLowerCase(Locale.US);
        if (packageName.equals(getPackageName().toLowerCase(Locale.US))) {
            return;
        }
        if (!looksLikeSmsSource(packageName)) {
            return;
        }

        Notification notification = sbn.getNotification();
        Bundle extras = notification != null ? notification.extras : null;
        String title = extras != null ? charSeqToString(extras.getCharSequence(Notification.EXTRA_TITLE)) : "";
        String text = extras != null ? charSeqToString(extras.getCharSequence(Notification.EXTRA_TEXT)) : "";

        if (SuppressedNotificationRegistry.matchesNotification(title, text, System.currentTimeMillis())) {
            cancelNotification(sbn.getKey());
        }
    }

    private static String charSeqToString(CharSequence value) {
        return value == null ? "" : value.toString();
    }

    private boolean looksLikeSmsSource(String packageName) {
        return packageName.contains("mms")
            || packageName.contains("messag")
            || packageName.contains("telephony")
            || packageName.contains("sms")
            || packageName.contains("hyperos");
    }
}
