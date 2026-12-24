package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CallEventDao {
    @Insert
    void insert(CallEventEntity entity);

    @Query("SELECT * FROM call_events ORDER BY timestampMs DESC LIMIT :limit")
    List<CallEventEntity> recent(int limit);

    @Query("DELETE FROM call_events WHERE id NOT IN (SELECT id FROM call_events ORDER BY timestampMs DESC LIMIT :keepCount)")
    void trimTo(int keepCount);
}
