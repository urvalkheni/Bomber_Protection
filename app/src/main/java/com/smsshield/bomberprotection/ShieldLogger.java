package com.smsshield.bomberprotection;

import android.util.Log;

import com.smsshield.core.forensics.SensitiveDataRedactor;

/**
 * Redacting logger wrapper preventing accidental OTP or phone-number leakage into logcat.
 */
public final class ShieldLogger {
    private ShieldLogger() {
    }

    public static void d(String tag, String message) {
        Log.d(tag, sanitize(message));
    }

    public static void w(String tag, String message) {
        Log.w(tag, sanitize(message));
    }

    public static void e(String tag, String message, Throwable t) {
        Log.e(tag, sanitize(message), t);
    }

    static String sanitize(String message) {
        if (message == null) {
            return "";
        }
        return SensitiveDataRedactor.redactOtps(message);
    }
}
