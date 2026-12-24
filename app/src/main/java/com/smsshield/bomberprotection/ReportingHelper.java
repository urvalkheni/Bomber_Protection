package com.smsshield.bomberprotection;

import android.content.Intent;
import android.net.Uri;

/**
 * User-initiated reporting intents for Indian telecom spam (1909), cybercrime (1930),
 * and official portals (Chakshu / Cybercrime.gov.in). Never auto-triggered.
 */
public final class ReportingHelper {
    public static final String CHAKSHU_URL = "https://sancharsaathi.gov.in";
    public static final String CYBERCRIME_URL = "https://cybercrime.gov.in";

    private ReportingHelper() {
    }

    public static Intent build1909SmsIntent(String topSender) {
        String safeSender = (topSender == null || topSender.trim().isEmpty())
            ? "UNKNOWN"
            : topSender.trim();
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:1909"));
        intent.putExtra("sms_body", "Spam " + safeSender + " SMS flood harassment");
        return intent;
    }

    public static Intent build1930DialIntent() {
        return new Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"));
    }

    public static Intent buildPortalIntent(String url) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(url));
    }
}
