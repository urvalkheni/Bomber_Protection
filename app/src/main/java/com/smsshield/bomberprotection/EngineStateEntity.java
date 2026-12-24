package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "engine_state")
public class EngineStateEntity {
    @PrimaryKey
    public int id = 1;

    public int schemaVersion;

    @NonNull
    public String escalation = "NORMAL";

    public long attackCooldownUntilMs;
    public long lockdownUntilMs;
    public long recoveryUntilMs;
    public long lastUpdatedMs;

    @NonNull
    public String otpGroupsJson = "[]";
}
