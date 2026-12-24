package com.smsshield.bomberprotection;

import android.content.Context;
import android.content.Intent;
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

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Lifecycle characterization tests for {@link SmsReceiver} and
 * {@link OemSmsNotificationListenerService}.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SmsReceiverAndLifecycleTest {
    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        ShieldDatabase.resetForTest();
        context.deleteDatabase("shield.db");
        ShieldEngine.resetForTest();
        SettingsStore.setShieldOn(context, true);
    }

    @After
    public void tearDown() {
        ShieldEngine.resetForTest();
        ShieldDatabase.resetForTest();
        context.deleteDatabase("shield.db");
    }

    @Test
    public void smsReceiver_ignoresNonDeliverIntent() {
        SmsReceiver receiver = new SmsReceiver();
        Intent wrongIntent = new Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION);
        receiver.onReceive(context, wrongIntent);
        List<AttackLogStore.LogItem> logs = AttackLogStore.getLogs(context);
        assertEquals(0, logs.size());
    }

    @Test
    public void baselineDefectF003_notificationListenerCancelsAllSmsPackagesWhenShieldOn() {
        OemSmsNotificationListenerService service = Robolectric.setupService(OemSmsNotificationListenerService.class);
        OemSmsNotificationListenerService spyService = Mockito.spy(service);

        StatusBarNotification sbn = Mockito.mock(StatusBarNotification.class);
        when(sbn.getPackageName()).thenReturn("com.google.android.apps.messaging");
        when(sbn.getKey()).thenReturn("0|com.google.android.apps.messaging|1|null|1000");

        Mockito.doNothing().when(spyService).cancelNotification(Mockito.anyString());
        spyService.onNotificationPosted(sbn);

        // Documents F-003 baseline: cancels unconditionally when Shield is ON.
        verify(spyService).cancelNotification("0|com.google.android.apps.messaging|1|null|1000");
    }
}
