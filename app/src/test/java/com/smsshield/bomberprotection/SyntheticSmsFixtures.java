package com.smsshield.bomberprotection;

import java.util.Arrays;
import java.util.List;

/**
 * Reusable synthetic SMS fixtures for deterministic regression and characterization tests.
 * All sender IDs, numbers, and OTP tokens are synthetic placeholders.
 */
public final class SyntheticSmsFixtures {
    private SyntheticSmsFixtures() {
    }

    public static final class SmsEvent {
        public final String sender;
        public final String body;
        public final String simContext;
        public final long offsetMs;

        public SmsEvent(String sender, String body, String simContext, long offsetMs) {
            this.sender = sender;
            this.body = body;
            this.simContext = simContext;
            this.offsetMs = offsetMs;
        }
    }

    public static List<SmsEvent> normalDailyTraffic() {
        return Arrays.asList(
            new SmsEvent("+15550101001", "Hey, are we still meeting at 5?", "slot_0", 0L),
            new SmsEvent("+15550101002", "Package out for delivery today.", "slot_0", 45_000L),
            new SmsEvent("VM-HDFCBK-S", "4821 is your OTP for login at hdfc.com", "slot_0", 90_000L)
        );
    }

    public static List<SmsEvent> legitimateReconnectBurst() {
        return Arrays.asList(
            new SmsEvent("+15550102001", "Reached home safely", "slot_0", 0L),
            new SmsEvent("+15550102002", "Call me when free", "slot_0", 800L),
            new SmsEvent("+15550102003", "Meeting moved to 4pm", "slot_0", 1_500L)
        );
    }

    public static List<SmsEvent> rotatingSenderOtpFlood() {
        String[] senders = {
            "VM-SHOP01-S", "JK-SHOP02-S", "BZ-SHOP03-S", "AD-SHOP04-S",
            "AX-SHOP05-S", "BP-SHOP06-S", "JD-SHOP07-S", "QP-SHOP08-S",
            "VK-SHOP09-S", "TM-SHOP10-S", "VM-SHOP11-S", "JK-SHOP12-S"
        };
        SmsEvent[] events = new SmsEvent[senders.length];
        for (int i = 0; i < senders.length; i++) {
            String otp = String.format("%04d", 1100 + i * 111);
            events[i] = new SmsEvent(
                senders[i],
                otp + " is your OTP to submit your query",
                "slot_0",
                i * 1_500L
            );
        }
        return Arrays.asList(events);
    }
}
