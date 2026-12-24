package com.smsshield.core.normalization;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates digit-stripped template hashes, campaign IDs, and domain extractions.
 */
public final class TemplateHasher {
    private static final Pattern DOMAIN_PATTERN = Pattern.compile("\\b(?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_DOMAIN_CAPTURE_PATTERN = Pattern.compile("(?:https?://)?([a-z0-9-]+(?:\\.[a-z0-9-]+)+)", Pattern.CASE_INSENSITIVE);

    private TemplateHasher() {
    }

    public static boolean containsDomain(String body) {
        if (body == null || body.isEmpty()) {
            return false;
        }
        return DOMAIN_PATTERN.matcher(body).find();
    }

    public static String extractDomain(String body) {
        if (body == null || body.isEmpty()) {
            return "";
        }
        Matcher matcher = URL_DOMAIN_CAPTURE_PATTERN.matcher(body);
        if (!matcher.find()) {
            return "";
        }
        String rawDomain = matcher.group(1);
        if (rawDomain == null) {
            return "";
        }
        String normalized = rawDomain.toLowerCase(Locale.US);
        if (normalized.startsWith("www.")) {
            normalized = normalized.substring(4);
        }
        return normalized;
    }

    public static String messageHash(String body) {
        String safeBody = body == null ? "" : body;
        String canonical = safeBody.toLowerCase(Locale.US)
            .replaceAll("\\d", "")
            .replaceAll("\\s+", " ")
            .trim();

        if (canonical.isEmpty()) {
            canonical = "empty";
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < Math.min(bytes.length, 8); i++) {
                hex.append(String.format(Locale.US, "%02x", bytes[i]));
            }
            return "otp_template_" + hex;
        } catch (NoSuchAlgorithmException e) {
            return "otp_template_" + Integer.toHexString(canonical.hashCode());
        }
    }

    public static String buildOtpGroupKey(String messageHash, String serviceIdentity, String simContext) {
        return simContext + "::" + serviceIdentity + "::" + messageHash;
    }

    public static String buildCampaignId(String messageHash, String serviceIdentity,
                                         String simContext, long nowMs, long window120sMs) {
        long windowBucket = nowMs / window120sMs;
        return messageHash + "_" + serviceIdentity + "_" + simContext + "_" + Long.toString(windowBucket, 36);
    }

    public static String sanitizeSimContext(String simContext) {
        if (simContext == null) {
            return "sim_unknown";
        }
        String normalized = simContext.trim().toLowerCase(Locale.US);
        if (normalized.isEmpty()) {
            return "sim_unknown";
        }
        return normalized.replaceAll("[^a-z0-9_:-]", "_");
    }
}
