package com.smsshield.bomberprotection;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsManager;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;

/**
 * Sends single or multipart SMS messages and records them in {@link Telephony.Sms.Sent}.
 */
public final class SmsSender {
    private SmsSender() {
    }

    public static boolean sendSms(Context context, String destination, String body) {
        if (destination == null || destination.trim().isEmpty()
            || body == null || body.trim().isEmpty()) {
            return false;
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        String safeDest = destination.trim();
        String safeBody = body.trim();
        try {
            SmsManager smsManager = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? context.getSystemService(SmsManager.class)
                : SmsManager.getDefault();
            if (smsManager == null) {
                return false;
            }

            ArrayList<String> parts = smsManager.divideMessage(safeBody);
            if (parts.size() > 1) {
                smsManager.sendMultipartTextMessage(safeDest, null, parts, null, null);
            } else {
                smsManager.sendTextMessage(safeDest, null, safeBody, null, null);
            }

            recordSent(context, safeDest, safeBody);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void recordSent(Context context, String destination, String body) {
        try {
            ContentValues values = new ContentValues();
            values.put(Telephony.Sms.ADDRESS, destination);
            values.put(Telephony.Sms.BODY, body);
            values.put(Telephony.Sms.DATE, System.currentTimeMillis());
            values.put(Telephony.Sms.READ, 1);
            values.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT);
            context.getContentResolver().insert(Telephony.Sms.Sent.CONTENT_URI, values);
        } catch (Exception ignored) {
        }
    }
}
