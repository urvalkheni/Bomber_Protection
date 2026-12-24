package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "behavioral_baselines")
public class BehavioralBaselineEntity {
    @PrimaryKey
    @NonNull
    public String simContext = "sim_unknown";

    public int sampleCount;
    public double emaRatePerMin;
    public double madRatePerMin;
    public long lastUpdatedMs;

    @NonNull
    @ColumnInfo(defaultValue = "'[]'")
    public String calmRatesJson = "[]";
}
