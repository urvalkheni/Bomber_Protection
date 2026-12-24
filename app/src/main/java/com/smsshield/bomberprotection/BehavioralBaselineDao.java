package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface BehavioralBaselineDao {
    @Query("SELECT * FROM behavioral_baselines WHERE simContext = :simContext LIMIT 1")
    BehavioralBaselineEntity bySim(String simContext);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(BehavioralBaselineEntity entity);
}
