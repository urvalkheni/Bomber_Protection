package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Minimal privacy-preserving call-screening log (stores masked caller ID only).
 */
@Entity(
    tableName = "call_events",
    indices = {@Index(value = {"timestampMs"})}
)
public class CallEventEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long timestampMs;

    @NonNull
    public String maskedCaller = "";

    @NonNull
    public String action = "ALLOW";

    @NonNull
    public String reason = "";

    public boolean correlatedWithSmsFlood;
}
