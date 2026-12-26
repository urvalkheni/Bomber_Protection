package com.smsshield.bomberprotection;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.PhoneNumberUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Persists allowed or restored SMS messages into {@link Telephony.Sms.Inbox}
 * with duplicate-delivery prevention.
 */
public final class SmsInboxWriter {
    enum WriteResult {
        INSERTED, ALREADY_PRESENT, FAILED
    }

    private static final long DUPLICATE_WINDOW_MS = 10_000L;
    private static final int MAX_RECENT_KEYS = 200;

    private static final Map<String, Long> RECENT_WRITES = new LinkedHashMap<String, Long>(MAX_RECENT_KEYS, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
            return size() > MAX_RECENT_KEYS;
        }
    };

    private SmsInboxWriter() {
    }

    public static boolean insertIfNotDuplicate(Context context, String sender, String body,
                                               long timestampMs, int subId) {
        return write(context, sender, body, timestampMs, subId) == WriteResult.INSERTED;
    }

    static synchronized WriteResult write(Context context, String sender, String body,
                                          long timestampMs, int subId) {
        String safeSender = sender == null ? "" : sender.trim();
        String safeBody = body == null ? "" : body;
        long safeTime = timestampMs > 0L ? timestampMs : System.currentTimeMillis();

        String dedupKey = buildDedupKey(safeSender, safeBody, subId, safeTime);
        Long previousMs = RECENT_WRITES.get(dedupKey);
        if (previousMs != null && (safeTime - previousMs) <= DUPLICATE_WINDOW_MS) {
            return WriteResult.ALREADY_PRESENT;
        }

        if (existsExactInInbox(context, safeSender, safeBody, safeTime, subId)) {
            RECENT_WRITES.put(dedupKey, safeTime);
            return WriteResult.ALREADY_PRESENT;
        }

        ContentValues values = new ContentValues();
        values.put(Telephony.Sms.ADDRESS, safeSender);
        values.put(Telephony.Sms.BODY, safeBody);
        values.put(Telephony.Sms.DATE, safeTime);
        values.put(Telephony.Sms.DATE_SENT, safeTime);
        values.put(Telephony.Sms.READ, 0);
        values.put(Telephony.Sms.SEEN, 0);
        values.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX);
        if (subId >= 0) {
            values.put(Telephony.Sms.SUBSCRIPTION_ID, subId);
        }

        try {
            Uri inserted = context.getContentResolver().insert(Telephony.Sms.Inbox.CONTENT_URI, values);
            if (inserted != null) {
                RECENT_WRITES.put(dedupKey, safeTime);
                return WriteResult.INSERTED;
            }
        } catch (Exception ignored) {
        }
        return WriteResult.FAILED;
    }

    public static boolean existsInInbox(Context context, String sender, String body, long sinceMs) {
        String safeSender = sender == null ? "" : sender.trim();
        String safeBody = body == null ? "" : body;
        String[] projection = new String[]{
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY
        };
        String selection = Telephony.Sms.DATE + " >= ?";
        String[] args = new String[]{Long.toString(Math.max(0L, sinceMs))};

        try (Cursor cursor = context.getContentResolver().query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            args,
            Telephony.Sms.DATE + " DESC"
        )) {
            if (cursor == null) {
                return false;
            }
            int addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
            int bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY);
            if (addrIdx < 0 || bodyIdx < 0) {
                return false;
            }
            while (cursor.moveToNext()) {
                String rowAddr = cursor.getString(addrIdx);
                String rowBody = cursor.getString(bodyIdx);
                if (safeBody.equals(rowBody) && sendersMatch(safeSender, rowAddr)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static boolean existsExactInInbox(Context context, String safeSender, String safeBody,
                                              long exactTimestampMs, int subId) {
        String[] projection = new String[]{
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.SUBSCRIPTION_ID
        };
        String selection = Telephony.Sms.DATE + " = ?";
        String[] args = new String[]{Long.toString(exactTimestampMs)};

        try (Cursor cursor = context.getContentResolver().query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            args,
            Telephony.Sms.DATE + " DESC"
        )) {
            if (cursor == null) {
                return false;
            }
            int addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS);
            int bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY);
            int subIdx = cursor.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID);
            if (addrIdx < 0 || bodyIdx < 0) {
                return false;
            }
            while (cursor.moveToNext()) {
                String rowAddr = cursor.getString(addrIdx);
                String rowBody = cursor.getString(bodyIdx);
                if (!safeBody.equals(rowBody) || !sendersMatch(safeSender, rowAddr)) {
                    continue;
                }
                if (subId >= 0 && subIdx >= 0) {
                    int rowSubId = cursor.getInt(subIdx);
                    if (rowSubId >= 0 && rowSubId != subId) {
                        continue;
                    }
                }
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    static synchronized void clearRecentWrites() {
        RECENT_WRITES.clear();
    }

    private static boolean sendersMatch(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return PhoneNumberUtils.compare(left, right) || left.equalsIgnoreCase(right);
    }

    private static String buildDedupKey(String sender, String body, int subId, long timestampMs) {
        String normalizedSender = sender.toUpperCase(Locale.US);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(body.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < Math.min(bytes.length, 8); i++) {
                hex.append(String.format(Locale.US, "%02x", bytes[i]));
            }
            return normalizedSender + "|" + subId + "|" + timestampMs + "|" + hex;
        } catch (NoSuchAlgorithmException e) {
            return normalizedSender + "|" + subId + "|" + timestampMs + "|" + body.hashCode();
        }
    }
}
