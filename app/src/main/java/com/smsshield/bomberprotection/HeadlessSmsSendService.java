package com.smsshield.bomberprotection;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.telephony.TelephonyManager;

import androidx.annotation.Nullable;

/**
 * Handles {@code RESPOND_VIA_MESSAGE} quick-reply intents from the system Telecom stack.
 */
public class HeadlessSmsSendService extends Service {
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && TelephonyManager.ACTION_RESPOND_VIA_MESSAGE.equals(intent.getAction())) {
            Uri data = intent.getData();
            String recipient = data != null ? data.getSchemeSpecificPart() : "";
            String body = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (recipient != null && !recipient.trim().isEmpty()
                && body != null && !body.trim().isEmpty()) {
                AppExecutors.io().execute(() -> {
                    SmsSender.sendSms(getApplicationContext(), recipient, body);
                    stopSelf(startId);
                });
                return START_NOT_STICKY;
            }
        }
        stopSelf(startId);
        return START_NOT_STICKY;
    }
}
