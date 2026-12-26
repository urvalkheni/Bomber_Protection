package com.smsshield.bomberprotection;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DeliveryRecordDao {
    @Insert
    long insert(DeliveryRecordEntity record);

    @Query("UPDATE delivery_records SET status = :status, body = '', updatedAtMs = :updatedAtMs WHERE id = :id")
    void updateStatus(long id, String status, long updatedAtMs);

    @Query("SELECT * FROM delivery_records WHERE status = 'PENDING' AND createdAtMs <= :olderThanMs ORDER BY createdAtMs ASC LIMIT 50")
    List<DeliveryRecordEntity> pendingOlderThan(long olderThanMs);

    @Query("DELETE FROM delivery_records WHERE status != 'PENDING' AND updatedAtMs < :cutoffMs")
    void deleteCompletedOlderThan(long cutoffMs);

    @Query("DELETE FROM delivery_records WHERE id NOT IN (SELECT id FROM delivery_records ORDER BY createdAtMs DESC LIMIT :keepCount)")
    void trimTo(int keepCount);
}
