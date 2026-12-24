package com.smsshield.core;

import com.smsshield.core.forensics.CampaignIncidentTracker;
import com.smsshield.core.forensics.SensitiveDataRedactor;
import com.smsshield.core.model.ShieldDecision;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Pure-JVM tests for Phase 11 {@link SensitiveDataRedactor} and {@link CampaignIncidentTracker}.
 */
public class CampaignForensicsTest {

    @Test
    public void sensitiveDataRedactor_neutralizesFormulaInjectionAndMasksOtpsAndPhones() {
        assertEquals("\"'=CMD('calc')\"", SensitiveDataRedactor.neutralizeCsvCell("=CMD('calc')"));
        assertEquals("\"'@SUM(1,1)\"", SensitiveDataRedactor.neutralizeCsvCell("@SUM(1,1)"));
        assertEquals("\"'+1+1\"", SensitiveDataRedactor.neutralizeCsvCell("+1+1"));
        assertEquals("\"+919876543210\"", SensitiveDataRedactor.neutralizeCsvCell("+919876543210"));

        assertEquals(
            "[OTP_REDACTED] is your verification code",
            SensitiveDataRedactor.redactOtps("482193 is your verification code")
        );
        assertEquals("+******3210", SensitiveDataRedactor.maskPhone("+919876543210"));
        assertEquals("VM-HDFCBK-S", SensitiveDataRedactor.maskPhone("VM-HDFCBK-S"));
        assertEquals(64, SensitiveDataRedactor.sha256Hex("sample").length());
    }

    @Test
    public void campaignIncidentTracker_groupsEventsTracksLifecycleAndDetectsRecurrence() {
        CampaignIncidentTracker tracker = new CampaignIncidentTracker();
        long base = 1_700_000_000_000L;

        ShieldDecision attack = ShieldDecision.quarantined(
            "otp_non_primary_quarantine",
            ShieldDecision.EscalationLevel.ATTACK,
            true, "VM", "otp_template_abc", "camp_1", "v4-adaptive-1"
        );
        ShieldDecision recovery = ShieldDecision.allow(
            ShieldDecision.EscalationLevel.RECOVERY,
            false, "VM", "otp_template_abc", "camp_1", "v4-adaptive-1"
        );

        tracker.recordEvent("otp_template_abc", "VM-SHOP1-S", "VM", "slot_0", attack, base);
        tracker.recordEvent("otp_template_abc", "JK-SHOP2-S", "JK", "slot_1", attack, base + 2_000L);
        CampaignIncidentTracker.IncidentRecord rec = tracker.recordEvent(
            "otp_template_abc", "BZ-SHOP3-S", "BZ", "slot_0", recovery, base + 120_000L
        );

        assertEquals(3, rec.messageCount);
        assertEquals(2, rec.suppressedCount);
        assertEquals(3, rec.uniqueSenders.size());
        assertEquals(2, rec.simContexts.size());
        assertEquals(ShieldDecision.EscalationLevel.ATTACK, rec.peakEscalation);
        assertEquals(CampaignIncidentTracker.Status.RECOVERING, rec.status);

        // Close idle incident after 10+ minutes, then observe recurrence.
        tracker.closeIdleIncidents(base + 800_000L);
        assertEquals(CampaignIncidentTracker.Status.CLOSED, rec.status);

        tracker.recordEvent("otp_template_abc", "VM-SHOP4-S", "VM", "slot_0", attack, base + 900_000L);
        assertEquals(1, rec.recurrenceCount);
        assertEquals(CampaignIncidentTracker.Status.ACTIVE, rec.status);
    }
}
