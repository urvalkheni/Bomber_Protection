package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Privacy-preserving bounded window event metadata (stores no SMS body or OTP).
 */
@Entity(
    tableName = "recent_events",
    indices = {@Index(value = {"timestampMs"})}
)
public class RecentEventEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String sender = "";

    @NonNull
    public String cluster = "UNKNOWN";

    @NonNull
    public String otpGroupKey = "";

    public long timestampMs;
}
