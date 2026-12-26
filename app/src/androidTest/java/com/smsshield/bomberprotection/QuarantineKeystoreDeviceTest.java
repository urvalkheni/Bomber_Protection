package com.smsshield.bomberprotection;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

public class QuarantineKeystoreDeviceTest {
    private static final String DB_NAME = "phase23-keystore-fixture.db";
    private static final String SENDER = "TEST-SENDER";
    private static final String BODY = "Synthetic private message";
    private static final long TIMESTAMP = 1_700_000_000_000L;

    @Test
    public void platformKeystoreEncryptsAndAuthenticatesRecordContext() {
        String first = QuarantineCrypto.encrypt(QuarantineCrypto.RecordType.ATTACK_LOG, SENDER, TIMESTAMP, BODY);
        String repeated = QuarantineCrypto.encrypt(QuarantineCrypto.RecordType.ATTACK_LOG, SENDER, TIMESTAMP, BODY);

        assertTrue(first.startsWith("enc_v1:"));
        assertNotEquals(first, repeated);
        assertEquals(BODY, QuarantineCrypto.decrypt(
            QuarantineCrypto.RecordType.ATTACK_LOG, SENDER, TIMESTAMP, first));
        assertThrows(IllegalStateException.class, () -> QuarantineCrypto.decrypt(
            QuarantineCrypto.RecordType.ATTACK_LOG, SENDER, TIMESTAMP + 1, first));
    }

    @Test
    public void roomUpgradeEncryptsLegacyBodiesUsingPlatformKeystore() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DB_NAME);
        try {
            seedLegacyDatabase(context);
            ShieldDatabase migrated = Room.databaseBuilder(context, ShieldDatabase.class, DB_NAME)
                .addMigrations(ShieldDatabase.MIGRATION_7_8)
                .build();
            try {
                AttackLogEntity log = migrated.attackLogDao().all().get(0);
                assertTrue(log.body.startsWith("enc_v1:"));
                assertFalse(log.body.contains(BODY));
                assertEquals(BODY, QuarantineCrypto.decrypt(
                    QuarantineCrypto.RecordType.ATTACK_LOG, log.sender, log.timestamp, log.body));

                List<DeliveryRecordEntity> pendingRows = migrated.deliveryRecordDao().pendingOlderThan(TIMESTAMP);
                assertEquals(1, pendingRows.size());
                DeliveryRecordEntity pending = pendingRows.get(0);
                assertTrue(pending.body.startsWith("enc_v1:"));
                assertEquals("", pending.dedupKey);
                assertEquals(BODY, QuarantineCrypto.decrypt(QuarantineCrypto.RecordType.DELIVERY_JOURNAL,
                    pending.sender, pending.createdAtMs, pending.body));
                try (android.database.Cursor completed = migrated.getOpenHelper().getReadableDatabase()
                        .query("SELECT body, dedupKey FROM delivery_records WHERE status = 'DELIVERED'")) {
                    assertTrue(completed.moveToFirst());
                    assertEquals("", completed.getString(0));
                    assertEquals("", completed.getString(1));
                }
            } finally {
                migrated.close();
            }
        } finally {
            context.deleteDatabase(DB_NAME);
        }
    }

    @Test
    public void isolatedAppEraseDeletesDatabaseAndRetiresItsKey() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assumeTrue("Erase is tested only in the disposable Phase 23 package",
            "com.smsshield.bomberprotection.phase23test".equals(context.getPackageName()));
        AttackLogStore.addLog(context, SENDER, BODY, "QUARANTINED", "device fixture");
        AttackLogEntity beforeErase = ShieldDatabase.get(context).attackLogDao().all().get(0);

        assertTrue(PrivacyPolicyManager.wipeAllUserData(context));
        assertFalse(context.getDatabasePath("shield.db").exists());
        assertThrows(IllegalStateException.class, () -> QuarantineCrypto.decrypt(
            QuarantineCrypto.RecordType.ATTACK_LOG, beforeErase.sender, beforeErase.timestamp, beforeErase.body));
        assertTrue(ShieldDatabase.get(context).attackLogDao().all().isEmpty());
    }

    private static void seedLegacyDatabase(Context context) {
        // V7 and V8 have the same table schema. The upgrade transforms data in place.
        ShieldDatabase fixture = Room.databaseBuilder(context, ShieldDatabase.class, DB_NAME).build();
        try {
            fixture.attackLogDao().insert(new AttackLogEntity(
                TIMESTAMP, SENDER, BODY, "QUARANTINED", "fixture", "ATTACK", "TEST", "fixture", ""
            ));
            DeliveryRecordEntity journal = new DeliveryRecordEntity();
            journal.sender = SENDER;
            journal.body = BODY;
            journal.dedupKey = "legacy-body-fingerprint";
            journal.createdAtMs = TIMESTAMP;
            fixture.deliveryRecordDao().insert(journal);
            journal.status = "DELIVERED";
            fixture.deliveryRecordDao().insert(journal);
        } finally {
            fixture.close();
        }

        try (SQLiteDatabase legacy = SQLiteDatabase.openDatabase(
            context.getDatabasePath(DB_NAME).getPath(), null, SQLiteDatabase.OPEN_READWRITE
        )) {
            legacy.setVersion(7);
        }
    }
}
