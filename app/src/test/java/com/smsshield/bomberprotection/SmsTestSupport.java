package com.smsshield.bomberprotection;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.Telephony;

import org.junit.rules.TestRule;
import org.junit.runners.model.Statement;
import org.robolectric.shadows.ShadowContentResolver;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.crypto.spec.SecretKeySpec;

final class SmsTestSupport {
    private SmsTestSupport() {}

    static TestRule runOffMainThread() {
        return (base, description) -> new Statement() {
            @Override
            public void evaluate() throws Throwable {
                Throwable failure = AppExecutors.io().submit(() -> {
                    try {
                        base.evaluate();
                        return null;
                    } catch (Throwable cause) {
                        return cause;
                    }
                }).get(30, TimeUnit.SECONDS);
                if (failure != null) {
                    throw failure;
                }
            }
        };
    }

    static QuarantineCrypto.KeySource installStorageKey() {
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        QuarantineCrypto.KeySource source = create -> key;
        QuarantineCrypto.setKeySourceForTest(source);
        return source;
    }

    static InboxProvider installInbox() {
        InboxProvider provider = new InboxProvider();
        ShadowContentResolver.registerProviderInternal("sms", provider);
        return provider;
    }

    static final class InboxProvider extends ContentProvider {
        private final List<ContentValues> messages = new ArrayList<>();
        volatile boolean unavailable;

        @Override public boolean onCreate() { return true; }

        @Override
        public synchronized Cursor query(Uri uri, String[] projection, String selection,
                                         String[] selectionArgs, String sortOrder) {
            MatrixCursor cursor = new MatrixCursor(projection);
            long since = Long.parseLong(selectionArgs[0]);
            for (ContentValues message : messages) {
                if (message.getAsLong(Telephony.Sms.DATE) >= since) {
                    MatrixCursor.RowBuilder row = cursor.newRow();
                    for (String column : projection) {
                        row.add(message.get(column));
                    }
                }
            }
            return cursor;
        }

        @Override
        public synchronized Uri insert(Uri uri, ContentValues values) {
            if (unavailable) {
                return null;
            }
            ContentValues message = new ContentValues(values);
            message.put(Telephony.Sms._ID, messages.size() + 1);
            messages.add(message);
            return Uri.withAppendedPath(uri, message.getAsString(Telephony.Sms._ID));
        }

        @Override public String getType(Uri uri) { throw new UnsupportedOperationException(); }
        @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
        @Override public int update(Uri uri, ContentValues values, String selection, String[] args) {
            throw new UnsupportedOperationException();
        }
    }
}
