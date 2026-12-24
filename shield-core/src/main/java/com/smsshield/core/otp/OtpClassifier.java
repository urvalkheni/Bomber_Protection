package com.smsshield.core.otp;

import com.smsshield.core.normalization.MessageNormalizer;

import java.util.regex.Pattern;

/**
 * Classifies whether a normalized message body contains an OTP-style numeric token.
 */
public final class OtpClassifier {
    private static final Pattern OTP_TOKEN_PATTERN = Pattern.compile("\\b\\d{4,8}\\b");

    private OtpClassifier() {
    }

    public static boolean containsOtpToken(String body) {
        String normalized = MessageNormalizer.normalizeForAnalysis(body);
        if (normalized.isEmpty()) {
            return false;
        }
        return OTP_TOKEN_PATTERN.matcher(normalized).find();
    }
}
