package com.smsshield.bomberprotection;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class QuarantineStorageTest {
    @Rule public final TestRule offMainThread = SmsTestSupport.runOffMainThread();

    private static final String SENDER = "VM-SAFE-S";
    private static final String BODY = "Your OTP is 9281";
    private Context context;
    private QuarantineCrypto.KeySource key;
    private SmsTestSupport.InboxProvider inbox;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        ShieldDatabase.closeInstance();
        ShieldEngine.resetState();
        SmsInboxWriter.clearRecentWrites();
        context.deleteDatabase("shield.db");
        key = SmsTestSupport.installStorageKey();
        inbox = SmsTestSupport.installInbox();
    }

    @After
    public void tearDown() {
        ShieldDatabase.closeInstance();
        QuarantineCrypto.setKeySourceForTest(null);
        context.deleteDatabase("shield.db");
    }

    @Test
    public void quarantineUsesUniqueCiphertextRejectsWrongContextAndRestores() throws Exception {
        AttackLogStore.addLog(context, SENDER, BODY, "QUARANTINED", "test");
        AttackLogStore.addLog(context, SENDER, BODY, "QUARANTINED", "test");
        var records = ShieldDatabase.get(context).attackLogDao().all();
        var record = records.get(0);
        assertTrue(record.body.startsWith("enc_v1:"));
        assertFalse(record.body.contains(BODY));
        assertNotEquals(record.body, records.get(1).body);
        assertThrows(IllegalStateException.class, () -> QuarantineCrypto.decrypt(
            QuarantineCrypto.RecordType.DELIVERY_JOURNAL, SENDER, record.timestamp, record.body));
        assertEquals(BODY, AttackLogStore.getLogs(context).get(0).body);
        assertTrue(AttackLogStore.restoreQuarantined(context, record.id));
        assertTrue(SmsInboxWriter.existsInInbox(context, SENDER, BODY, 0L));

        String json = new String(Files.readAllBytes(AttackLogStore.exportJson(context).toPath()), StandardCharsets.UTF_8);
        assertFalse(json.contains("9281"));
        assertFalse(json.contains("enc_v1"));
    }

    @Test
    public void keyUnavailableFailsOpenWithoutWritingPlaintext() {
        SettingsStore.setShieldOn(context, true);
        SettingsStore.setContactsOnly(context, true);
        QuarantineCrypto.setKeySourceForTest(create -> {
            throw new GeneralSecurityException("Keystore unavailable");
        });

        long now = System.currentTimeMillis();
        SmsDeliveryCoordinator.handleIncomingSms(context, SENDER, BODY, "slot_0", 1, now);
        assertTrue(SmsInboxWriter.existsInInbox(context, SENDER, BODY, now));
        assertEquals("", ShieldDatabase.get(context).attackLogDao().all().get(0).body);
    }

    @Test
    public void simultaneousStorageFailureRaisesAnAlertWithoutMessageContent() {
        SettingsStore.setShieldOn(context, true);
        SettingsStore.setContactsOnly(context, true);
        inbox.unavailable = true;
        shadowOf((Application) context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        QuarantineCrypto.setKeySourceForTest(create -> {
            throw new GeneralSecurityException("Keystore unavailable");
        });

        long now = System.currentTimeMillis();
        SmsDeliveryCoordinator.handleIncomingSms(context, SENDER, BODY, "slot_0", 1, now);
        var rows = ShieldDatabase.get(context).attackLogDao().all();
        assertEquals("inbox_write_unrecoverable", rows.get(0).reason);
        assertEquals("", rows.get(0).body);
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        var posted = shadowOf(notifications).getAllNotifications();
        assertEquals(1, posted.size());
        assertEquals(context.getString(R.string.sms_storage_error_title),
            posted.get(0).extras.getString(Notification.EXTRA_TITLE));
        assertEquals(context.getString(R.string.sms_storage_error_message),
            posted.get(0).extras.getString(Notification.EXTRA_TEXT));
    }

    @Test
    public void missingKeyLeavesQuarantineAvailableForRetry() {
        AttackLogStore.addLog(context, SENDER, BODY, "QUARANTINED", "test");
        AttackLogEntity stored = ShieldDatabase.get(context).attackLogDao().all().get(0);
        QuarantineCrypto.setKeySourceForTest(create -> {
            throw new GeneralSecurityException("Keystore unavailable");
        });
        assertFalse(AttackLogStore.restoreQuarantined(context, stored.id));
        AttackLogEntity retained = ShieldDatabase.get(context).attackLogDao().byId(stored.id);
        assertNotNull(retained);
        assertEquals("QUARANTINED", retained.action);
        assertEquals(stored.body, retained.body);

        QuarantineCrypto.setKeySourceForTest(key);
        assertTrue(AttackLogStore.restoreQuarantined(context, stored.id));
    }

    @Test
    public void failedMigrationRollsBackAndCanBeRetried() {
        seedVersionSeven();
        AtomicInteger attempts = new AtomicInteger();
        QuarantineCrypto.setKeySourceForTest(create -> {
            if (attempts.incrementAndGet() >= 2) {
                throw new GeneralSecurityException("Migration interrupted");
            }
            return key.getKey(create);
        });

        assertThrows(IllegalStateException.class, () -> ShieldDatabase.get(context).attackLogDao().all());
        ShieldDatabase.closeInstance();
        try (SQLiteDatabase raw = SQLiteDatabase.openDatabase(
            context.getDatabasePath("shield.db").getPath(), null, SQLiteDatabase.OPEN_READONLY
        ); Cursor rows = raw.rawQuery("SELECT body FROM attack_logs", null)) {
            assertEquals(7, raw.getVersion());
            assertTrue(rows.moveToFirst());
            assertEquals(BODY, rows.getString(0));
        }

        QuarantineCrypto.setKeySourceForTest(key);
        assertEquals(BODY, AttackLogStore.getLogs(context).get(0).body);
        DeliveryRecordEntity pending = ShieldDatabase.get(context).deliveryRecordDao().pendingOlderThan(1000L).get(0);
        assertTrue(pending.body.startsWith("enc_v1:"));
        assertEquals(BODY, QuarantineCrypto.decrypt(QuarantineCrypto.RecordType.DELIVERY_JOURNAL,
            pending.sender, pending.createdAtMs, pending.body));
    }

    @Test
    public void eraseClearsDatabaseExportsSettingsAndSuppressionCache() throws Exception {
        AttackLogStore.addLog(context, SENDER, BODY, "QUARANTINED", "test");
        var export = AttackLogStore.exportJson(context);
        SettingsStore.addWhitelist(context, SENDER);
        long now = System.currentTimeMillis();
        SuppressedNotificationRegistry.recordSuppressed(SENDER, BODY, now);

        assertTrue(PrivacyPolicyManager.wipeAllUserData(context));
        assertFalse(export.exists());
        assertTrue(ShieldDatabase.get(context).attackLogDao().all().isEmpty());
        assertTrue(SettingsStore.getWhitelist(context).isEmpty());
        assertFalse(SuppressedNotificationRegistry.matchesNotification(SENDER, BODY, now));
    }

    private void seedVersionSeven() {
        ShieldDatabase db = ShieldDatabase.get(context);
        db.attackLogDao().insert(new AttackLogEntity(
            1000L, SENDER, BODY, "QUARANTINED", "test", "ATTACK", "VM", "test", ""
        ));
        DeliveryRecordEntity pending = new DeliveryRecordEntity();
        pending.sender = SENDER;
        pending.body = BODY;
        pending.createdAtMs = 1000L;
        db.deliveryRecordDao().insert(pending);
        ShieldDatabase.closeInstance();

        try (SQLiteDatabase raw = SQLiteDatabase.openDatabase(
            context.getDatabasePath("shield.db").getPath(), null, SQLiteDatabase.OPEN_READWRITE
        )) {
            raw.setVersion(7);
        }
    }
}
