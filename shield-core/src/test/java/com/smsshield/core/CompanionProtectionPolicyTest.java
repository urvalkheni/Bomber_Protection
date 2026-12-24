package com.smsshield.core;

import com.smsshield.core.policy.CompanionProtectionPolicy;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM tests for Phase 13 {@link CompanionProtectionPolicy} and Android 15+ redacted fallback.
 */
public class CompanionProtectionPolicyTest {

    @Test
    public void singleSenderRedactedChat_neverTriggersSuppression() {
        CompanionProtectionPolicy policy = new CompanionProtectionPolicy();
        long base = 1_700_000_000_000L;

        for (int i = 0; i < 6; i++) {
            assertFalse(policy.shouldSuppressCompanionRedacted(
                "Alice", "Sensitive notification content hidden", base + i * 2_000L
            ));
        }
    }

    @Test
    public void multiSenderRedactedBurst_triggersCompanionSuppression() {
        CompanionProtectionPolicy policy = new CompanionProtectionPolicy();
        long base = 1_700_000_000_000L;

        assertFalse(policy.shouldSuppressCompanionRedacted("VM-SHOP1", "Sensitive notification content hidden", base));
        assertFalse(policy.shouldSuppressCompanionRedacted("JK-SHOP2", "Sensitive notification content hidden", base + 1_000L));
        assertFalse(policy.shouldSuppressCompanionRedacted("BZ-SHOP3", "Sensitive notification content hidden", base + 2_000L));
        assertFalse(policy.shouldSuppressCompanionRedacted("AD-SHOP4", "Sensitive notification content hidden", base + 3_000L));
        assertTrue(policy.shouldSuppressCompanionRedacted("AX-SHOP5", "Sensitive notification content hidden", base + 4_000L));
    }

    @Test
    public void nonRedactedNormalNotification_doesNotTriggerRedactedFallback() {
        CompanionProtectionPolicy policy = new CompanionProtectionPolicy();
        long base = 1_700_000_000_000L;
        for (int i = 0; i < 6; i++) {
            assertFalse(policy.shouldSuppressCompanionRedacted(
                "Sender" + i, "Hey, see you soon!", base + i * 1_000L
            ));
        }
    }
}
