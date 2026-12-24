package com.smsshield.bomberprotection;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Durable delivery journal for reconciling interrupted SMS processing with {@link android.provider.Telephony.Sms.Inbox}.
 */
@Entity(
    tableName = "delivery_records",
    indices = {@Index(value = {"status"}), @Index(value = {"createdAtMs"})}
)
public class DeliveryRecordEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String dedupKey = "";

    @NonNull
    public String sender = "";

    @NonNull
    public String body = "";

    @NonNull
    public String simContext = "sim_unknown";

    public int subId = -1;

    @NonNull
    public String status = "PENDING";

    public long createdAtMs;
    public long updatedAtMs;
}
