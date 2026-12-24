package com.smsshield.bomberprotection;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Receives WAP_PUSH_DELIVER for MMS role eligibility.
 * Note: MMS payload parsing and filtering are currently unsupported and explicitly disclosed.
 */
public class MmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        ShieldLogger.d("MmsReceiver", "Received WAP_PUSH_DELIVER (MMS filtering unsupported)");
    }
}
