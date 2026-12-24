package com.smsshield.bomberprotection;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import com.smsshield.core.policy.CompanionProtectionPolicy;

import java.util.Locale;

/**
 * Scoped OEM notification suppression listener.
 * - In FULL_DEFAULT_SMS mode: cancels third-party/OEM SMS notifications ONLY when
 *   correlated with {@link SuppressedNotificationRegistry}.
 * - In COMPANION_NOTIFICATION mode: supports Android 15+ redacted-notification burst
 *   fallback via {@link CompanionProtectionPolicy} without cancelling single-sender chats.
 */
public class OemSmsNotificationListenerService extends NotificationListenerService {
    private static final CompanionProtectionPolicy COMPANION_POLICY = new CompanionProtectionPolicy();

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
        long nowMs = System.currentTimeMillis();

        if (SuppressedNotificationRegistry.matchesNotification(title, text, nowMs)) {
            cancelNotification(sbn.getKey());
            return;
        }

        if (SettingsStore.getProtectionMode(this) == CompanionProtectionPolicy.ProtectionMode.COMPANION_NOTIFICATION
            && COMPANION_POLICY.shouldSuppressCompanionRedacted(title, text, nowMs)) {
            cancelNotification(sbn.getKey());
        }
    }

    static void resetState() {
        COMPANION_POLICY.reset();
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
