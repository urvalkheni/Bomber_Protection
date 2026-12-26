package com.smsshield.bomberprotection;

import android.app.Notification;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Telephony;
import android.service.notification.StatusBarNotification;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Lifecycle & delivery reliability tests for Phase 03:
 * - {@link SmsReceiver}
 * - {@link SmsDeliveryCoordinator}
 * - {@link SmsInboxWriter}
 * - {@link OemSmsNotificationListenerService}
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SmsReceiverAndLifecycleTest {
    private Context context;
    private SmsTestSupport.InboxProvider inbox;

    @Before
    public void setUp() {
        SmsTestSupport.installStorageKey();
        context = ApplicationProvider.getApplicationContext();
        inbox = SmsTestSupport.installInbox();
        ShieldDatabase.closeInstance();
        context.deleteDatabase("shield.db");
        ShieldEngine.resetState();
        SmsInboxWriter.clearRecentWrites();
        SuppressedNotificationRegistry.clear();
        SettingsStore.setShieldOn(context, true);
    }

    @After
    public void tearDown() {
        QuarantineCrypto.setKeySourceForTest(null);
        ShieldEngine.resetState();
        SmsInboxWriter.clearRecentWrites();
        SuppressedNotificationRegistry.clear();
        ShieldDatabase.closeInstance();
        context.deleteDatabase("shield.db");
    }

    private <T> T runOnIo(Callable<T> task) throws Exception {
        Future<T> future = AppExecutors.io().submit(task);
        return future.get();
    }

    @Test
    public void smsReceiver_ignoresNonDeliverIntent() throws Exception {
        SmsReceiver receiver = new SmsReceiver();
        Intent wrongIntent = new Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION);
        receiver.onReceive(context, wrongIntent);
        List<AttackLogStore.LogItem> logs = runOnIo(() -> AttackLogStore.getLogs(context));
        assertEquals(0, logs.size());
    }

    @Test
    public void smsDeliveryCoordinator_persistsAllowedSmsAndPreventsExactDuplicatesOnly() throws Exception {
        long now = System.currentTimeMillis();
        runOnIo(() -> {
            SmsDeliveryCoordinator.handleIncomingSms(
                context, "+15550101234", "OK", "slot_0", 1, now, now
            );
            return null;
        });

        assertTrue(SmsInboxWriter.existsInInbox(context, "+15550101234", "OK", now - 5_000L));
        // Exact same sender, body, subId, and timestamp is deduplicated.
        assertFalse(SmsInboxWriter.insertIfNotDuplicate(context, "+15550101234", "OK", now, 1));
        // Distinct message 2 seconds later with identical body must still be delivered.
        assertTrue(SmsInboxWriter.insertIfNotDuplicate(context, "+15550101234", "OK", now + 2_000L, 1));
        // Same timestamp/body on a different SIM must still be delivered.
        assertTrue(SmsInboxWriter.insertIfNotDuplicate(context, "+15550101234", "OK", now, 2));
    }

    @Test
    public void queueOverflow_deliversFailOpenOffMainThreadAndFinishesPendingResult() throws Exception {
        long now = System.currentTimeMillis();
        BroadcastReceiver.PendingResult pendingResult = Mockito.mock(BroadcastReceiver.PendingResult.class);
        CountDownLatch finished = new CountDownLatch(1);
        Mockito.doAnswer(invocation -> {
            finished.countDown();
            return null;
        }).when(pendingResult).finish();

        SmsReceiver.SmsTask task = new SmsReceiver.SmsTask(
            context,
            "+15550108888",
            "Queue overflow emergency message",
            "slot_1",
            2,
            now,
            now,
            pendingResult
        );

        // Must not throw IllegalStateException on main thread (Room queries are dispatched to IO).
        SmsReceiver.handleOverflow(task);

        assertTrue("PendingResult.finish() was not called", finished.await(5, TimeUnit.SECONDS));
        verify(pendingResult).finish();
        assertTrue(SmsInboxWriter.existsInInbox(
            context, "+15550108888", "Queue overflow emergency message", now - 5_000L
        ));
    }

    @Test
    public void failOpen_retriesAfterProviderFailureWithoutAnEngineDecision() throws Exception {
        long now = System.currentTimeMillis();
        inbox.unavailable = true;

        runOnIo(() -> {
            SmsDeliveryCoordinator.deliverFailOpen(
                context, "+15550101235", "Call me after lunch", now, 1, "test_fail_open"
            );
            List<DeliveryRecordEntity> pending = ShieldDatabase.get(context).deliveryRecordDao().pendingOlderThan(now);
            assertEquals(1, pending.size());
            assertTrue(pending.get(0).body.startsWith("enc_v1:"));
            assertFalse(pending.get(0).body.contains("Call me after lunch"));
            assertEquals(0, SmsDeliveryCoordinator.reconcilePendingDeliveries(context, now + 6_000L));

            inbox.unavailable = false;
            assertEquals(1, SmsDeliveryCoordinator.reconcilePendingDeliveries(context, now + 7_000L));
            assertEquals(0, SmsDeliveryCoordinator.reconcilePendingDeliveries(context, now + 8_000L));
            return null;
        });
    }

    @Test
    public void notificationListener_preservesLegitimateAndCancelsOnlyCorrelatedSuppressed() {
        OemSmsNotificationListenerService service = Robolectric.setupService(OemSmsNotificationListenerService.class);
        OemSmsNotificationListenerService spyService = Mockito.spy(service);
        Mockito.doNothing().when(spyService).cancelNotification(Mockito.anyString());

        // 1. Unmatched legitimate notification must NOT be cancelled.
        StatusBarNotification legitSbn = mockSbn("com.google.android.apps.messaging", "key-legit", "Alice", "Dinner tonight?");
        spyService.onNotificationPosted(legitSbn);
        verify(spyService, never()).cancelNotification("key-legit");

        // 2. Correlated suppressed notification MUST be cancelled.
        SuppressedNotificationRegistry.recordSuppressed("VM-SPAM-S", "4321 is your OTP flood", System.currentTimeMillis());
        StatusBarNotification spamSbn = mockSbn("com.google.android.apps.messaging", "key-spam", "VM-SPAM-S", "4321 is your OTP flood");
        spyService.onNotificationPosted(spamSbn);
        verify(spyService).cancelNotification("key-spam");
    }

    @Test
    public void deliveryJournal_reconcilesInterruptedPendingDeliveriesIdempotently() throws Exception {
        long now = System.currentTimeMillis();
        runOnIo(() -> {
            DeliveryRecordEntity pending = new DeliveryRecordEntity();
            pending.sender = "+15550109999";
            pending.body = QuarantineCrypto.encrypt(QuarantineCrypto.RecordType.DELIVERY_JOURNAL,
                pending.sender, now - 10_000L, "Interrupted message");
            pending.simContext = "slot_0";
            pending.subId = 1;
            pending.dedupKey = pending.sender + "|" + pending.body.hashCode();
            pending.status = "PENDING";
            pending.createdAtMs = now - 10_000L;
            pending.updatedAtMs = now - 10_000L;
            ShieldDatabase.get(context).deliveryRecordDao().insert(pending);
            return null;
        });

        int firstRun = runOnIo(() -> SmsDeliveryCoordinator.reconcilePendingDeliveries(context, now));
        int secondRun = runOnIo(() -> SmsDeliveryCoordinator.reconcilePendingDeliveries(context, now + 1_000L));

        assertEquals(1, firstRun);
        assertEquals(0, secondRun);
        assertTrue(SmsInboxWriter.existsInInbox(context, "+15550109999", "Interrupted message", now - 20_000L));
    }

    private static StatusBarNotification mockSbn(String pkg, String key, String title, String text) {
        StatusBarNotification sbn = Mockito.mock(StatusBarNotification.class);
        Notification notification = new Notification();
        Bundle extras = new Bundle();
        extras.putCharSequence(Notification.EXTRA_TITLE, title);
        extras.putCharSequence(Notification.EXTRA_TEXT, text);
        notification.extras = extras;

        when(sbn.getPackageName()).thenReturn(pkg);
        when(sbn.getKey()).thenReturn(key);
        when(sbn.getNotification()).thenReturn(notification);
        return sbn;
    }
}
