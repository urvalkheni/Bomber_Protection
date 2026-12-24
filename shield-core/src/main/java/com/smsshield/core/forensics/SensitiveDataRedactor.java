package com.smsshield.core.forensics;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Privacy-preserving redaction, CSV formula-injection neutralization, and SHA-256 export hashing.
 */
public final class SensitiveDataRedactor {
    private static final Pattern OTP_DIGITS_PATTERN = Pattern.compile("\\b\\d{4,8}\\b");

    private SensitiveDataRedactor() {
    }

    /**
     * Masks 4-8 digit OTP tokens in forensic text while preserving template structure.
     */
    public static String redactOtps(String body) {
        if (body == null || body.isEmpty()) {
            return "";
        }
        return OTP_DIGITS_PATTERN.matcher(body).replaceAll("[OTP_REDACTED]");
    }

    /**
     * Masks numeric phone numbers while leaving alphanumeric DLT sender IDs readable.
     */
    public static String maskPhone(String sender) {
        if (sender == null || sender.trim().isEmpty()) {
            return "UNKNOWN";
        }
        String trimmed = sender.trim();
        if (!trimmed.matches("^\\+?[0-9\\s-]{7,}$")) {
            return trimmed;
        }
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() <= 4) {
            return "****";
        }
        String prefix = trimmed.startsWith("+") ? "+" : "";
        return prefix + "******" + digits.substring(digits.length() - 4);
    }

    /**
     * Neutralizes spreadsheet formula injection (=, +, -, @, tab, CR) while preserving
     * valid numeric phone numbers like +919876543210.
     */
    public static String neutralizeCsvCell(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            boolean isFormulaChar = first == '=' || first == '@' || first == '\t' || first == '\r';
            boolean isSignFormula = (first == '+' || first == '-')
                && !safe.matches("^\\+[0-9]{7,15}$");
            if (isFormulaChar || isSignFormula) {
                safe = "'" + safe;
            }
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    public static String sha256Hex(String content) {
        String safe = content == null ? "" : content;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(safe.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format(Locale.US, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(safe.hashCode());
        }
    }
}
