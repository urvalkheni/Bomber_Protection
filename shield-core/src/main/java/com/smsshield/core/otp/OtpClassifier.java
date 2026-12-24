package com.smsshield.core.otp;

import com.smsshield.core.normalization.MessageNormalizer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Classifies whether a normalized message body contains an OTP-style token
 * while filtering out common currency amounts and masked account numbers.
 */
public final class OtpClassifier {
    private static final Pattern OTP_TOKEN_PATTERN = Pattern.compile("\\b\\d{4,8}\\b");
    private static final Pattern CURRENCY_PREFIX_PATTERN = Pattern.compile(
        "(?:rs\\.?|inr|usd|eur|gbp|\\$|₹|€|£)\\s*$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MASKED_ACCOUNT_PATTERN = Pattern.compile(
        "(?:xx+|\\*{2,})\\s*\\d{3,6}|\\d{3,6}\\s*(?:xx+|\\*{2,})",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SMS_RETRIEVER_OR_WEBOTP = Pattern.compile(
        "(?:^<#>\\s|@[a-z0-9.-]+\\s+#\\d{4,8})",
        Pattern.CASE_INSENSITIVE
    );

    private OtpClassifier() {
    }

    public static boolean containsOtpToken(String body) {
        String normalized = MessageNormalizer.normalizeForAnalysis(body);
        if (normalized.isEmpty()) {
            return false;
        }
        if (SMS_RETRIEVER_OR_WEBOTP.matcher(normalized).find()) {
            return true;
        }

        String withoutMasked = MASKED_ACCOUNT_PATTERN.matcher(normalized).replaceAll(" ");
        Matcher matcher = OTP_TOKEN_PATTERN.matcher(withoutMasked);
        while (matcher.find()) {
            int start = matcher.start();
            String prefix = withoutMasked.substring(Math.max(0, start - 10), start);
            if (CURRENCY_PREFIX_PATTERN.matcher(prefix).find()) {
                continue;
            }
            return true;
        }
        return false;
    }
}
