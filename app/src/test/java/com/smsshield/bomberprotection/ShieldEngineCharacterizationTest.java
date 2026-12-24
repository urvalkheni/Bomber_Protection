package com.smsshield.bomberprotection;

import android.content.Context;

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
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Baseline characterization and safety tests for {@link ShieldEngine}.
 * Captures current V2 behavior before Phase 03+ refactoring.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShieldEngineCharacterizationTest {
    @Rule public final TestRule offMainThread = SmsTestSupport.runOffMainThread();

    private Context context;
    private AtomicLong testClockMs;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        testClockMs = new AtomicLong(1_700_000_000_000L);
        SettingsStore.setClockForTest(testClockMs::get);
        context.getSharedPreferences("shield_settings", Context.MODE_PRIVATE).edit().clear().commit();
        ShieldDatabase.resetForTest();
        ShieldEngine.resetForTest();
        SettingsStore.setShieldOn(context, true);
        SettingsStore.setContactsOnly(context, false);
        SettingsStore.setStrictPolicy(context, true);
    }

    @After
    public void tearDown() {
        ShieldEngine.resetForTest();
        ShieldDatabase.resetForTest();
        SettingsStore.resetClockForTest();
    }

    @Test
    public void shieldOff_allowsAllTraffic() {
        SettingsStore.setShieldOn(context, false);
        ShieldEngine.Decision decision = ShieldEngine.evaluate(
            context,
            "VM-UNKNOWN-S",
            "9999 is your OTP",
            "slot_0",
            testClockMs.get()
        );
        assertEquals(ShieldEngine.Action.ALLOW, decision.action);
        assertFalse(decision.shouldSuppressDelivery());
    }

    @Test
    public void normalDailyTraffic_isAllowed() {
        long base = testClockMs.get();
        for (SyntheticSmsFixtures.SmsEvent event : SyntheticSmsFixtures.normalDailyTraffic()) {
            ShieldEngine.Decision decision = ShieldEngine.evaluate(
                context,
                event.sender,
                event.body,
                event.simContext,
                base + event.offsetMs
            );
            assertEquals(ShieldEngine.Action.ALLOW, decision.action);
        }
        assertEquals(ShieldEngine.EscalationLevel.NORMAL, ShieldEngine.getCurrentEscalation());
    }

    @Test
    public void legitimateReconnectBurst_threeMessagesAllowed() {
        long base = testClockMs.get();
        for (SyntheticSmsFixtures.SmsEvent event : SyntheticSmsFixtures.legitimateReconnectBurst()) {
            ShieldEngine.Decision decision = ShieldEngine.evaluate(
                context,
                event.sender,
                event.body,
                event.simContext,
                base + event.offsetMs
            );
            assertEquals(ShieldEngine.Action.ALLOW, decision.action);
        }
    }

    @Test
    public void rotatingSenderOtpFlood_selectsPrimaryAndQuarantinesFloodAndEscalates() {
        long base = testClockMs.get();
        List<SyntheticSmsFixtures.SmsEvent> flood = SyntheticSmsFixtures.rotatingSenderOtpFlood();

        ShieldEngine.Decision first = ShieldEngine.evaluate(
            context, flood.get(0).sender, flood.get(0).body, flood.get(0).simContext, base
        );
        assertEquals(ShieldEngine.Action.ALLOW, first.action);
        assertEquals("otp_primary_selected", first.reason);

        int quarantinedCount = 0;
        ShieldEngine.Decision last = first;
        for (int i = 1; i < flood.size(); i++) {
            SyntheticSmsFixtures.SmsEvent event = flood.get(i);
            last = ShieldEngine.evaluate(
                context, event.sender, event.body, event.simContext, base + event.offsetMs
            );
            if (last.action == ShieldEngine.Action.QUARANTINED) {
                quarantinedCount++;
            }
        }

        // Cross-prefix DLT senders trigger campaignLockMode at 7 events, quarantining the rest.
        assertTrue("Expected at least 5 rotating flood OTPs to be quarantined, got " + quarantinedCount, quarantinedCount >= 5);
        assertTrue(
            "Expected ATTACK or LOCKDOWN escalation",
            last.escalation == ShieldEngine.EscalationLevel.ATTACK
                || last.escalation == ShieldEngine.EscalationLevel.LOCKDOWN
        );
        assertTrue(ShieldEngine.isPanicModeActive());
    }

    @Test
    public void primaryOtpLateOverride_upgradesToKnownServiceWithDomain() {
        long base = testClockMs.get();
        ShieldEngine.Decision weakFirst = ShieldEngine.evaluate(
            context,
            "XX-RAND01-S",
            "4123 is your OTP",
            "slot_0",
            base
        );
        assertEquals(ShieldEngine.Action.ALLOW, weakFirst.action);

        ShieldEngine.Decision strongSecond = ShieldEngine.evaluate(
            context,
            "VM-HDFCBK-S",
            "9821 is your OTP for login at hdfc.com",
            "slot_0",
            base + 2_000L
        );
        assertEquals(ShieldEngine.Action.ALLOW, strongSecond.action);
    }

    @Test
    public void expectOtpWindow_allowsResendAndExpiresDeterministically() {
        long base = testClockMs.get();
        SettingsStore.startExpectOtpWindowForService(context, "example.com", 60_000L);
        assertTrue(SettingsStore.isExpectOtpWindowActive(context, base, "example.com"));

        ShieldEngine.Decision d1 = ShieldEngine.evaluate(
            context, "VM-SERVIC-S", "1234 is your OTP for example.com", "slot_0", base + 1_000L
        );
        ShieldEngine.Decision d2 = ShieldEngine.evaluate(
            context, "VM-SERVIC-S", "5678 is your OTP for example.com", "slot_0", base + 5_000L
        );
        assertEquals(ShieldEngine.Action.ALLOW, d1.action);
        assertEquals(ShieldEngine.Action.ALLOW, d2.action);
        assertTrue(
            "otp_resend_same_sender".equals(d2.reason)
                || "otp_primary_override_protected".equals(d2.reason)
        );

        // Advance controllable clock past 60s window
        testClockMs.addAndGet(65_000L);
        assertFalse(SettingsStore.isExpectOtpWindowActive(context, testClockMs.get(), "example.com"));
    }

    @Test
    public void contactsOnlyMode_quarantinesUnknownAndAllowsWhitelist() {
        SettingsStore.setContactsOnly(context, true);
        SettingsStore.addWhitelist(context, "+15550199999");

        ShieldEngine.Decision unknown = ShieldEngine.evaluate(
            context, "+15550100000", "Hello", "slot_0", testClockMs.get()
        );
        assertEquals(ShieldEngine.Action.QUARANTINED, unknown.action);
        assertEquals("contacts_only_policy", unknown.reason);

        ShieldEngine.Decision whitelisted = ShieldEngine.evaluate(
            context, "+15550199999", "Hello", "slot_0", testClockMs.get() + 1_000L
        );
        assertEquals(ShieldEngine.Action.ALLOW, whitelisted.action);
    }

    @Test
    public void malformedEmptyAndUnicodeInputs_doNotThrowAndProduceSameDigitsStrippedHash() {
        long base = testClockMs.get();
        ShieldEngine.Decision empty = ShieldEngine.evaluate(context, null, null, null, base);
        assertEquals(ShieldEngine.Action.ALLOW, empty.action);

        ShieldEngine.Decision otp1 = ShieldEngine.evaluate(
            context, "VM-TEST-S", "1234 is your OTP \u2714", "slot_0", base + 1_000L
        );
        ShieldEngine.Decision otp2 = ShieldEngine.evaluate(
            context, "JK-TEST-S", "9876 is your OTP \u2714", "slot_0", base + 2_000L
        );
        assertEquals(otp1.messageHash, otp2.messageHash);
        assertNotEquals("", otp1.messageHash);
    }

    @Test
    public void antiPoisoningF016Fixed_threeOtpsDoNotAutoTrustUnknownSender() {
        // Phase 07 fix for F-016: 3 OTPs (even spaced) must NOT grant permanent learned trust.
        long base = testClockMs.get();
        String sender = "VM-TRIAL1-S";
        for (int i = 0; i < 3; i++) {
            ShieldEngine.Decision d = ShieldEngine.evaluate(
                context,
                sender,
                (1000 + i) + " is your verification code for trial" + i + ".example",
                "slot_0",
                base + i * 360_000L
            );
            assertEquals(ShieldEngine.Action.ALLOW, d.action);
        }
        assertFalse(SettingsStore.getLearnedTrustedSenders(context).contains(sender));
    }
}
