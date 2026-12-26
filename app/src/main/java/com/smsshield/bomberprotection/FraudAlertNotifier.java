package com.smsshield.bomberprotection;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/**
 * Posts bounded, high-visibility fraud-smokescreen warnings without exposing OTPs or bodies.
 */
public final class FraudAlertNotifier {
    static final String CHANNEL_ID = "fraud_smokescreen_channel";
    private static final int NOTIFICATION_ID = 6301;
    private static final long ALERT_COOLDOWN_MS = 15_000L;

    private static volatile long lastAlertMs = 0L;

    private FraudAlertNotifier() {
    }

    public static synchronized void notifyCriticalAlert(Context context, String sender,
                                                        String category, boolean panicActive,
                                                        boolean hasSuspiciousUrl, long nowMs) {
        if ((nowMs - lastAlertMs) < ALERT_COOLDOWN_MS) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        lastAlertMs = nowMs;
        Context appContext = context.getApplicationContext();
        ensureChannel(appContext);

        String displaySender = (sender == null || sender.trim().isEmpty())
            ? appContext.getString(R.string.unknown_sender_label)
            : sender.trim();

        String title = panicActive
            ? appContext.getString(R.string.fraud_smokescreen_title)
            : appContext.getString(R.string.critical_alert_title);

        String text = hasSuspiciousUrl
            ? appContext.getString(R.string.fraud_suspicious_url_text, displaySender, category)
            : appContext.getString(R.string.fraud_smokescreen_text, displaySender, category);

        Intent logsIntent = new Intent(appContext, AttackLogActivity.class);
        logsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            logsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM);

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, builder.build());
    }

    static void clearCooldown() {
        lastAlertMs = 0L;
    }

    private static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.fraud_alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(context.getString(R.string.fraud_alert_channel_desc));
        manager.createNotificationChannel(channel);
    }
}
