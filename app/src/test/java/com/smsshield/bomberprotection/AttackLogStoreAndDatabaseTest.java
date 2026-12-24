package com.smsshield.bomberprotection;

import android.content.Context;

import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AttackLogStoreAndDatabaseTest {
    @Rule public final TestRule offMainThread = SmsTestSupport.runOffMainThread();

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        ShieldDatabase.resetForTest();
        context.deleteDatabase("shield.db");
        SmsInboxWriter.resetForTest();
        SmsTestSupport.installInbox();
    }

    @After
    public void tearDown() {
        ShieldDatabase.resetForTest();
        context.deleteDatabase("shield.db");
    }

    @Test
    public void migration1To2_preservesExistingLogsAndCreatesNewTables() {
        SupportSQLiteOpenHelper.Configuration config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration_test.db")
            .callback(new SupportSQLiteOpenHelper.Callback(1) {
                @Override
                public void onCreate(SupportSQLiteDatabase db) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS attack_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timestamp INTEGER NOT NULL, sender TEXT NOT NULL, body TEXT NOT NULL, action TEXT NOT NULL, reason TEXT NOT NULL, escalation TEXT NOT NULL, cluster TEXT NOT NULL, templateHash TEXT NOT NULL)");
                    db.execSQL("INSERT INTO attack_logs (timestamp, sender, body, action, reason, escalation, cluster, templateHash) VALUES (1000, 'VM-TEST', '1234 OTP', 'QUARANTINED', 'test', 'ATTACK', 'VM', 'hash1')");
                }

                @Override
                public void onUpgrade(SupportSQLiteDatabase db, int oldVersion, int newVersion) {
                }
            })
            .build();

        try (SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(config)) {
            SupportSQLiteDatabase db = helper.getWritableDatabase();
            ShieldDatabase.MIGRATION_1_2.migrate(db);

            try (android.database.Cursor c = db.query("SELECT sender, campaignId FROM attack_logs")) {
                assertTrue(c.moveToFirst());
                assertEquals("VM-TEST", c.getString(0));
                assertEquals("", c.getString(1));
            }
            try (android.database.Cursor c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('sender_cluster_reputation','campaign_fingerprint')")) {
                assertEquals(2, c.getCount());
            }

            ShieldDatabase.MIGRATION_2_3.migrate(db);
            try (android.database.Cursor c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('engine_state','recent_events','delivery_records')")) {
                assertEquals(3, c.getCount());
            }

            ShieldDatabase.MIGRATION_3_4.migrate(db);
            try (android.database.Cursor c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name = 'call_events'")) {
                assertEquals(1, c.getCount());
            }

            ShieldDatabase.MIGRATION_4_5.migrate(db);
            try (android.database.Cursor c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name = 'behavioral_baselines'")) {
                assertEquals(1, c.getCount());
            }

            ShieldDatabase.MIGRATION_5_6.migrate(db);
            try (android.database.Cursor c = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name = 'protection_incidents'")) {
                assertEquals(1, c.getCount());
            }

            db.execSQL("INSERT INTO behavioral_baselines VALUES ('slot_0', 5, 1.0, 0.5, 1000)");
            ShieldDatabase.MIGRATION_6_7.migrate(db);
            try (android.database.Cursor c = db.query("SELECT calmRatesJson FROM behavioral_baselines WHERE simContext = 'slot_0'")) {
                assertTrue(c.moveToFirst());
                assertEquals("[]", c.getString(0));
            }
        } finally {
            context.deleteDatabase("migration_test.db");
        }
    }

    @Test
    public void addLogAndStatsAndGrouping_workAndTrimTo200() {
        for (int i = 0; i < 205; i++) {
            AttackLogStore.addLog(
                context,
                "VM-SEND-" + i,
                (1000 + i) + " is your OTP for shop.example",
                "QUARANTINED",
                "otp_non_primary_quarantine",
                "ATTACK",
                "VM",
                "otp_template_abc",
                "camp_1"
            );
        }

        List<AttackLogStore.LogItem> logs = AttackLogStore.getLogs(context);
        assertEquals(200, logs.size());

        AttackLogStore.Stats stats = AttackLogStore.getStats(context);
        assertEquals(200, stats.quarantinedToday);
        assertEquals(200, stats.attackersToday);

        List<AttackLogStore.QuarantineGroup> groups = AttackLogStore.getQuarantineOtpGroups(context);
        assertEquals(1, groups.size());
        assertEquals("shop.example", groups.get(0).serviceIdentity);
        assertEquals(200, groups.get(0).count);
    }

    @Test
    public void exportCsvAndJson_produceValidFiles() throws Exception {
        AttackLogStore.addLog(
            context,
            "VM-BANK-S",
            "5555 is your OTP",
            "QUARANTINED",
            "high_risk_quarantine",
            "ATTACK",
            "VM",
            "otp_template_xyz",
            "camp_xyz"
        );

        File csv = AttackLogStore.exportCsv(context);
        File json = AttackLogStore.exportJson(context);
        assertTrue(csv.exists());
        assertTrue(json.exists());

        String csvContent = new String(Files.readAllBytes(csv.toPath()), StandardCharsets.UTF_8);
        assertTrue(csvContent.startsWith("timestamp,sender,cluster,decision,reason,message_hash,campaign_id,escalation"));
        assertTrue(csvContent.contains("\"VM-BANK-S\""));

        String jsonContent = new String(Files.readAllBytes(json.toPath()), StandardCharsets.UTF_8);
        assertTrue(jsonContent.contains("\"campaign_id\": \"camp_xyz\""));
    }

    @Test
    public void restoreQuarantined_isSafeAndIdempotent() {
        AttackLogStore.addLog(context, "VM-SAFE-S", "Hello", "ALLOW", "allowed");
        long allowId = AttackLogStore.getLogs(context).get(0).id;
        assertFalse(AttackLogStore.restoreQuarantined(context, allowId));

        AttackLogStore.addLog(
            context, "VM-OTP-S", "7788 is your OTP", "QUARANTINED", "otp_non_primary_quarantine"
        );
        long qId = AttackLogStore.getLogs(context).get(0).id;
        assertTrue(AttackLogStore.restoreQuarantined(context, qId));
        // Second restore call must be idempotent and return true without error.
        assertTrue(AttackLogStore.restoreQuarantined(context, qId));
        assertEquals("RESTORED", AttackLogStore.getLogs(context).get(0).action);
    }
}
