package com.smsshield.bomberprotection;

import android.app.NotificationManager;
import android.app.job.JobScheduler;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;

/** Erases Shield data without opening a database that may require a missing encryption key. */
public final class PrivacyPolicyManager {
    private PrivacyPolicyManager() {}

    public static boolean wipeAllUserData(Context context) {
        Context appContext = context.getApplicationContext();
        synchronized (SmsDeliveryCoordinator.class) {
            JobScheduler jobs = appContext.getSystemService(JobScheduler.class);
            if (jobs != null) {
                jobs.cancel(RetentionJobService.JOB_ID);
            }
            ShieldDatabase.closeInstance();
            File database = appContext.getDatabasePath("shield.db");
            SQLiteDatabase.deleteDatabase(database);
            boolean erased = !database.exists()
                && !new File(database.getPath() + "-wal").exists()
                && !new File(database.getPath() + "-shm").exists()
                && !new File(database.getPath() + "-journal").exists();
            if (erased) {
                erased = QuarantineCrypto.deleteKeyAfterErase();
            }
            erased &= appContext.getSharedPreferences("shield_settings", Context.MODE_PRIVATE).edit().clear().commit();
            erased &= appContext.getSharedPreferences("otp_filter_notifications", Context.MODE_PRIVATE).edit().clear().commit();
            erased &= deleteRecursive(new File(appContext.getFilesDir(), "exports"));

            ShieldEngine.resetState();
            SmsInboxWriter.clearRecentWrites();
            SuppressedNotificationRegistry.clear();
            OemSmsNotificationListenerService.resetState();
            ShieldCallScreeningService.resetState();
            FraudAlertNotifier.clearCooldown();

            NotificationManager notifications = appContext.getSystemService(NotificationManager.class);
            if (notifications != null) {
                notifications.cancelAll();
            }
            return erased;
        }
    }

    private static boolean deleteRecursive(File file) {
        boolean erased = true;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                erased &= deleteRecursive(child);
            }
        }
        return (!file.exists() || file.delete()) && erased;
    }
}
