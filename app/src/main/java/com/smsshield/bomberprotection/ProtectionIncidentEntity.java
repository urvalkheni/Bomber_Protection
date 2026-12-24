package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "protection_incidents",
    indices = {@Index(value = {"lastSeenMs"}), @Index(value = {"status"})}
)
public class ProtectionIncidentEntity {
    @PrimaryKey
    @NonNull
    public String incidentId = "";

    @NonNull
    public String templateHash = "";

    @NonNull
    public String topCluster = "UNKNOWN";

    @NonNull
    public String peakEscalation = "NORMAL";

    @NonNull
    public String configVersion = "";

    @NonNull
    public String status = "ACTIVE";

    public long startedAtMs;
    public long lastSeenMs;
    public long peakAtMs;
    public int messageCount;
    public int suppressedCount;
    public int uniqueSenderCount;
    public int recurrenceCount;

    @NonNull
    @ColumnInfo(defaultValue = "'[]'")
    public String senderKeysJson = "[]";

    @ColumnInfo(defaultValue = "0")
    public long recoveredAtMs;

    @ColumnInfo(defaultValue = "0")
    public long closedAtMs;
}
