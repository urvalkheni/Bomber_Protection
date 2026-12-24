package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface EngineStateDao {
    @Query("SELECT * FROM engine_state WHERE id = 1 LIMIT 1")
    EngineStateEntity get();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(EngineStateEntity entity);

    @Query("DELETE FROM engine_state")
    void clear();
}
