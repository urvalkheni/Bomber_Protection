package com.smsshield.bomberprotection;

import android.content.Context;
import android.database.Cursor;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
    entities = {
        AttackLogEntity.class,
        SenderClusterReputationEntity.class,
        CampaignFingerprintEntity.class,
        EngineStateEntity.class,
        RecentEventEntity.class,
        DeliveryRecordEntity.class,
        CallEventEntity.class,
        BehavioralBaselineEntity.class,
        ProtectionIncidentEntity.class
    },
    version = 8,
    exportSchema = false
)
public abstract class ShieldDatabase extends RoomDatabase {
    private static volatile ShieldDatabase instance;

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE attack_logs ADD COLUMN campaignId TEXT NOT NULL DEFAULT ''");
            db.execSQL("CREATE TABLE IF NOT EXISTS sender_cluster_reputation (cluster TEXT NOT NULL, totalCount INTEGER NOT NULL, blockedCount INTEGER NOT NULL, silencedCount INTEGER NOT NULL, quarantinedCount INTEGER NOT NULL, lastSeenMs INTEGER NOT NULL, PRIMARY KEY(cluster))");
            db.execSQL("CREATE TABLE IF NOT EXISTS campaign_fingerprint (campaignId TEXT NOT NULL, templateHash TEXT NOT NULL, topCluster TEXT NOT NULL, highestEscalation TEXT NOT NULL, firstSeenMs INTEGER NOT NULL, lastSeenMs INTEGER NOT NULL, totalCount INTEGER NOT NULL, uniqueSenderCount INTEGER NOT NULL, PRIMARY KEY(campaignId))");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS engine_state (id INTEGER NOT NULL, schemaVersion INTEGER NOT NULL, escalation TEXT NOT NULL, attackCooldownUntilMs INTEGER NOT NULL, lockdownUntilMs INTEGER NOT NULL, recoveryUntilMs INTEGER NOT NULL, lastUpdatedMs INTEGER NOT NULL, otpGroupsJson TEXT NOT NULL, PRIMARY KEY(id))");
            db.execSQL("CREATE TABLE IF NOT EXISTS recent_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sender TEXT NOT NULL, cluster TEXT NOT NULL, otpGroupKey TEXT NOT NULL, timestampMs INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_recent_events_timestampMs ON recent_events (timestampMs)");
            db.execSQL("CREATE TABLE IF NOT EXISTS delivery_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dedupKey TEXT NOT NULL, sender TEXT NOT NULL, body TEXT NOT NULL, simContext TEXT NOT NULL, subId INTEGER NOT NULL, status TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_delivery_records_status ON delivery_records (status)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_delivery_records_createdAtMs ON delivery_records (createdAtMs)");
        }
    };

    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS call_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timestampMs INTEGER NOT NULL, maskedCaller TEXT NOT NULL, action TEXT NOT NULL, reason TEXT NOT NULL, correlatedWithSmsFlood INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_call_events_timestampMs ON call_events (timestampMs)");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS behavioral_baselines (simContext TEXT NOT NULL, sampleCount INTEGER NOT NULL, emaRatePerMin REAL NOT NULL, madRatePerMin REAL NOT NULL, lastUpdatedMs INTEGER NOT NULL, PRIMARY KEY(simContext))");
        }
    };

    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS protection_incidents (incidentId TEXT NOT NULL, templateHash TEXT NOT NULL, topCluster TEXT NOT NULL, peakEscalation TEXT NOT NULL, configVersion TEXT NOT NULL, status TEXT NOT NULL, startedAtMs INTEGER NOT NULL, lastSeenMs INTEGER NOT NULL, peakAtMs INTEGER NOT NULL, messageCount INTEGER NOT NULL, suppressedCount INTEGER NOT NULL, uniqueSenderCount INTEGER NOT NULL, recurrenceCount INTEGER NOT NULL, PRIMARY KEY(incidentId))");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_protection_incidents_lastSeenMs ON protection_incidents (lastSeenMs)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_protection_incidents_status ON protection_incidents (status)");
        }
    };

    static final Migration MIGRATION_6_7 = new Migration(6, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE behavioral_baselines ADD COLUMN calmRatesJson TEXT NOT NULL DEFAULT '[]'");
            db.execSQL("ALTER TABLE protection_incidents ADD COLUMN senderKeysJson TEXT NOT NULL DEFAULT '[]'");
            db.execSQL("ALTER TABLE protection_incidents ADD COLUMN recoveredAtMs INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE protection_incidents ADD COLUMN closedAtMs INTEGER NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            encryptBodies(db, "attack_logs", "timestamp", QuarantineCrypto.RecordType.ATTACK_LOG);
            db.execSQL("UPDATE delivery_records SET dedupKey = ''");
            db.execSQL("UPDATE delivery_records SET body = '' WHERE status != 'PENDING'");
            encryptBodies(db, "delivery_records", "createdAtMs", QuarantineCrypto.RecordType.DELIVERY_JOURNAL);
        }
    };

    private static void encryptBodies(SupportSQLiteDatabase db, String table, String timeColumn,
                                      QuarantineCrypto.RecordType type) {
        try (Cursor rows = db.query("SELECT id, sender, " + timeColumn + ", body FROM " + table + " WHERE body != ''")) {
            while (rows.moveToNext()) {
                String ciphertext = QuarantineCrypto.encrypt(type, rows.getString(1), rows.getLong(2), rows.getString(3));
                db.execSQL("UPDATE " + table + " SET body = ? WHERE id = ?", new Object[]{ciphertext, rows.getLong(0)});
            }
        }
    }

    public abstract AttackLogDao attackLogDao();

    public abstract SenderClusterReputationDao senderClusterReputationDao();

    public abstract CampaignFingerprintDao campaignFingerprintDao();

    public abstract EngineStateDao engineStateDao();

    public abstract RecentEventDao recentEventDao();

    public abstract DeliveryRecordDao deliveryRecordDao();

    public abstract CallEventDao callEventDao();

    public abstract BehavioralBaselineDao behavioralBaselineDao();

    public abstract ProtectionIncidentDao protectionIncidentDao();

    public static ShieldDatabase get(Context context) {
        if (instance == null) {
            synchronized (ShieldDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.getApplicationContext(),
                        ShieldDatabase.class,
                        "shield.db"
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                        .build();
                }
            }
        }
        return instance;
    }

    static void closeInstance() {
        synchronized (ShieldDatabase.class) {
            if (instance != null) {
                instance.close();
                instance = null;
            }
        }
    }
}
