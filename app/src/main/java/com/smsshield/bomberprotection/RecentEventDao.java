package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RecentEventDao {
    @Query("SELECT * FROM recent_events WHERE timestampMs >= :sinceMs ORDER BY timestampMs ASC LIMIT :limit")
    List<RecentEventEntity> recentSince(long sinceMs, int limit);

    @Insert
    void insertAll(List<RecentEventEntity> events);

    @Query("DELETE FROM recent_events")
    void clear();
}
