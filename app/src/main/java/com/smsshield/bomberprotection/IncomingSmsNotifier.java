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
 * Posts standard user notifications for legitimate (ALLOWed) incoming SMS.
 */
public final class IncomingSmsNotifier {
    static final String CHANNEL_ID = "incoming_sms_channel";
    private static final int NOTIFICATION_BASE_ID = 5200;

    private IncomingSmsNotifier() {
    }

    public static void notifyIncomingSms(Context context, String sender, String body) {
        if (!canNotify(context)) {
            return;
        }

        Context appContext = context.getApplicationContext();
        ensureChannel(appContext);

        String displaySender = (sender == null || sender.trim().isEmpty())
            ? appContext.getString(R.string.unknown_sender_label)
            : sender.trim();
        String displayBody = body == null ? "" : body.trim();

        Intent openIntent = new Intent(appContext, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
            appContext,
            displaySender.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle(displaySender)
            .setContentText(displayBody)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(displayBody))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE);

        int notificationId = NOTIFICATION_BASE_ID + Math.abs(displaySender.hashCode() % 500);
        postNotification(appContext, notificationId, builder);
    }

    static void notifyDeliveryUnavailable(Context context) {
        if (!canNotify(context)) {
            return;
        }
        ensureChannel(context);
        NotificationCompat.Builder alert = new NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(context.getString(R.string.sms_storage_error_title))
            .setContentText(context.getString(R.string.sms_storage_error_message))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true);
        postNotification(context, 5199, alert);
    }

    private static void postNotification(Context context, int id, NotificationCompat.Builder builder) {
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build());
        } catch (SecurityException permissionRevoked) {
            // A permission change during delivery must not interrupt SMS handling.
        }
    }

    private static boolean canNotify(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
            || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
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
            context.getString(R.string.incoming_sms_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(context.getString(R.string.incoming_sms_channel_desc));
        manager.createNotificationChannel(channel);
    }
}
