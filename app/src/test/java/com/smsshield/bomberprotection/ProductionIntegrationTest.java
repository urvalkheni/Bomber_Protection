package com.smsshield.bomberprotection;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ProductionIntegrationTest {
    @Rule public final TestRule offMainThread = SmsTestSupport.runOffMainThread();

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        ShieldDatabase.resetForTest();
        ShieldEngine.resetForTest();
        context.deleteDatabase("shield.db");
        SettingsStore.setShieldOn(context, true);
    }

    @After
    public void tearDown() {
        ShieldEngine.resetForTest();
        ShieldDatabase.resetForTest();
        context.deleteDatabase("shield.db");
    }

    @Test
    public void receiverEnginePersistsAndReloadsCalmBaseline() {
        long now = 1_700_000_000_000L;
        ShieldEngine.evaluate(context, "VM-SAFE-S", "Package delivery today", "slot_0", now);
        BehavioralBaselineEntity baseline = ShieldDatabase.get(context).behavioralBaselineDao().bySim("slot_0");
        assertNotNull(baseline);
        assertEquals(1, baseline.sampleCount);

        ShieldEngine.resetForTest();
        ShieldDatabase.resetForTest();
        ShieldEngine.evaluate(context, "VM-SAFE-S", "Package delivered", "slot_0", now + 65_000L);
        BehavioralBaselineEntity reloaded = ShieldDatabase.get(context).behavioralBaselineDao().bySim("slot_0");
        assertEquals(2, reloaded.sampleCount);
        assertEquals("[1,1]", reloaded.calmRatesJson);
    }

    @Test
    public void evaluatedCampaignPersistsClosesAndRecursFromRoom() {
        long now = 1_700_000_000_000L;
        List<SyntheticSmsFixtures.SmsEvent> events = SyntheticSmsFixtures.rotatingSenderOtpFlood();
        replay(events, now);
        ProtectionIncidentEntity first = ShieldDatabase.get(context).protectionIncidentDao().recent(1).get(0);
        assertEquals("ACTIVE", first.status);
        assertTrue(first.suppressedCount > 0);
        assertFalse(first.senderKeysJson.contains(events.get(0).sender));

        ShieldEngine.resetForTest();
        ShieldDatabase.resetForTest();
        AttackLogStore.enforceRetention(context, now + TimeUnit.MINUTES.toMillis(20));
        ProtectionIncidentEntity closed = ShieldDatabase.get(context).protectionIncidentDao().byId(first.incidentId);
        assertEquals("CLOSED", closed.status);

        replay(events, now + TimeUnit.MINUTES.toMillis(30));
        ProtectionIncidentEntity recurring = ShieldDatabase.get(context).protectionIncidentDao().byId(first.incidentId);
        assertEquals("ACTIVE", recurring.status);
        assertEquals(1, recurring.recurrenceCount);
        assertTrue(recurring.suppressedCount > first.suppressedCount);
    }

    @Test
    public void applicationSchedulesRetentionAndExpiryPreservesPendingDelivery() {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        JobInfo job = scheduler.getPendingJob(RetentionJobService.JOB_ID);
        assertNotNull(job);
        assertTrue(job.isPersisted());
        assertTrue(job.isPeriodic());

        long now = System.currentTimeMillis();
        long old = now - TimeUnit.DAYS.toMillis(SettingsStore.getRetentionDays(context) + 1);
        ShieldDatabase db = ShieldDatabase.get(context);
        db.attackLogDao().insert(new AttackLogEntity(
            old, "VM-SAFE-S", "Old fixture", "ALLOW", "test", "NORMAL", "VM", "test", ""
        ));
        DeliveryRecordEntity pending = new DeliveryRecordEntity();
        pending.createdAtMs = old;
        pending.updatedAtMs = old;
        pending.status = "PENDING";
        db.deliveryRecordDao().insert(pending);

        AttackLogStore.enforceRetention(context, now);
        assertEquals(0, db.attackLogDao().all().size());
        assertEquals(1, db.deliveryRecordDao().pendingOlderThan(now).size());
    }

    @Test
    public void reportingIntentsRequireTheUserToComposeOrDial() {
        Intent compose = ReportingHelper.build1909SmsIntent();
        assertEquals(Intent.ACTION_SENDTO, compose.getAction());
        assertEquals("smsto:1909", compose.getDataString());
        assertFalse(compose.hasExtra("sms_body"));
        Intent dial = ReportingHelper.build1930DialIntent();
        assertEquals(Intent.ACTION_DIAL, dial.getAction());
        assertEquals("tel:1930", dial.getDataString());
    }

    private void replay(List<SyntheticSmsFixtures.SmsEvent> events, long start) {
        for (SyntheticSmsFixtures.SmsEvent event : events) {
            ShieldEngine.evaluate(context, event.sender, event.body, event.simContext, start + event.offsetMs);
        }
    }
}
