package com.smsshield.bomberprotection;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.telephony.PhoneNumberUtils;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.smsshield.core.calls.CallDecision;
import com.smsshield.core.calls.CallEvent;
import com.smsshield.core.calls.CallScreeningPolicy;
import com.smsshield.core.model.ShieldDecision;

import java.util.Set;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Optional Android {@link CallScreeningService} for call-bombing defense.
 * Fails open within 1.5s to respect platform call-screening response deadlines.
 */
public class ShieldCallScreeningService extends CallScreeningService {
    private static final long SCREENING_DEADLINE_MS = 1_500L;
    private static final int MAX_CALL_LOG_ITEMS = 200;
    private static final CallScreeningPolicy POLICY = new CallScreeningPolicy();

    @Override
    public void onScreenCall(@NonNull Call.Details callDetails) {
        if (!SettingsStore.isCallScreeningEnabled(this)) {
            respondToCall(callDetails, new CallResponse.Builder().build());
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            && callDetails.getCallDirection() != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, new CallResponse.Builder().build());
            return;
        }

        String caller = callDetails.getHandle() != null
            ? callDetails.getHandle().getSchemeSpecificPart()
            : "";
        long nowMs = System.currentTimeMillis();

        CallDecision decision;
        try {
            Future<CallDecision> future = AppExecutors.io().submit(() -> evaluateCall(caller, nowMs));
            decision = future.get(SCREENING_DEADLINE_MS, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
            // Fail open on timeout or error so legitimate calls are never blocked.
            respondToCall(callDetails, new CallResponse.Builder().build());
            return;
        }

        CallResponse.Builder response = new CallResponse.Builder();
        if (decision.action == CallDecision.CallAction.REJECT) {
            response.setDisallowCall(true)
                .setRejectCall(true)
                .setSkipNotification(true);
        } else if (decision.action == CallDecision.CallAction.SILENCE
            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            response.setSilenceCall(true);
        }

        respondToCall(callDetails, response.build());
    }

    static void resetState() {
        POLICY.reset();
    }

    private CallDecision evaluateCall(String caller, long nowMs) {
        boolean whitelisted = isWhitelisted(this, caller);
        boolean contact = isContact(this, caller);
        ShieldDecision.EscalationLevel smsEsc = ShieldDecision.EscalationLevel.valueOf(
            ShieldEngine.getCurrentEscalation().name()
        );

        CallEvent event = new CallEvent(
            caller,
            nowMs,
            smsEsc,
            SettingsStore.isCallScreeningEnabled(this),
            SettingsStore.isRejectCallsDuringFlood(this),
            SettingsStore.isEmergencyCallLockdown(this),
            contact,
            whitelisted
        );
        CallDecision decision = POLICY.evaluate(event);
        logCallEvent(caller, decision, nowMs);
        return decision;
    }

    private void logCallEvent(String caller, CallDecision decision, long nowMs) {
        try {
            CallEventEntity entity = new CallEventEntity();
            entity.timestampMs = nowMs;
            entity.maskedCaller = maskCaller(caller);
            entity.action = decision.action.name();
            entity.reason = decision.reason;
            entity.correlatedWithSmsFlood = decision.correlatedWithSmsFlood;

            CallEventDao dao = ShieldDatabase.get(this).callEventDao();
            dao.insert(entity);
            dao.trimTo(MAX_CALL_LOG_ITEMS);
        } catch (Throwable ignored) {
        }
    }

    static String maskCaller(String caller) {
        if (caller == null || caller.trim().isEmpty()) {
            return "UNKNOWN";
        }
        String trimmed = caller.trim();
        if (trimmed.length() <= 4) {
            return "****";
        }
        return "***" + trimmed.substring(trimmed.length() - 4);
    }

    private static boolean isWhitelisted(Context context, String caller) {
        if (caller == null || caller.isEmpty()) {
            return false;
        }
        Set<String> white = SettingsStore.getWhitelist(context);
        for (String w : white) {
            if (PhoneNumberUtils.compare(caller, w) || caller.equalsIgnoreCase(w)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isContact(Context context, String caller) {
        if (caller == null || caller.isEmpty()) {
            return false;
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        String normalized = PhoneNumberUtils.normalizeNumber(caller);
        if (normalized == null || normalized.isEmpty()) {
            normalized = caller;
        }
        try (android.database.Cursor cursor = context.getContentResolver().query(
            android.net.Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, android.net.Uri.encode(normalized)),
            new String[]{ContactsContract.PhoneLookup._ID},
            null,
            null,
            null
        )) {
            return cursor != null && cursor.moveToFirst();
        } catch (Exception ignored) {
            return false;
        }
    }
}
