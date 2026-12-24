package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ProtectionIncidentDao {
    @Query("SELECT * FROM protection_incidents WHERE incidentId = :id")
    ProtectionIncidentEntity byId(String id);

    @Query("SELECT * FROM protection_incidents ORDER BY lastSeenMs DESC LIMIT :limit")
    List<ProtectionIncidentEntity> recent(int limit);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ProtectionIncidentEntity entity);

    @Query("UPDATE protection_incidents SET status = 'CLOSED', closedAtMs = :nowMs WHERE status != 'CLOSED' AND lastSeenMs <= :cutoffMs")
    void closeIdle(long cutoffMs, long nowMs);

    @Query("DELETE FROM protection_incidents WHERE lastSeenMs < :cutoffMs")
    void deleteOlderThan(long cutoffMs);

    @Query("DELETE FROM protection_incidents")
    void clear();
}
