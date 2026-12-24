package com.smsshield.bomberprotection;

import android.content.Context;

import java.io.File;

/**
 * Provides user-initiated full data erasure and retention enforcement (DPDP Act 2023 alignment).
 */
public final class PrivacyPolicyManager {
    private PrivacyPolicyManager() {
    }

    public static void wipeAllUserData(Context context) {
        Context appContext = context.getApplicationContext();
        AttackLogStore.deleteAllForensicData(appContext);
        ShieldDatabase.get(appContext).clearAllTables();
        appContext.getSharedPreferences("shield_settings", Context.MODE_PRIVATE).edit().clear().apply();
        appContext.getSharedPreferences("otp_filter_notifications", Context.MODE_PRIVATE).edit().clear().apply();

        File internalExports = new File(appContext.getFilesDir(), "exports");
        deleteRecursive(internalExports);
    }

    private static void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }
}
