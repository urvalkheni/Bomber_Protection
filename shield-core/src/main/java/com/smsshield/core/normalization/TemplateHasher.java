package com.smsshield.core.normalization;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates digit-stripped template hashes, Jaccard similarity, campaign IDs, and domain extractions.
 */
public final class TemplateHasher {
    private static final Pattern DOMAIN_PATTERN = Pattern.compile("\\b(?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_DOMAIN_CAPTURE_PATTERN = Pattern.compile("(?:https?://)?([a-z0-9-]+(?:\\.[a-z0-9-]+)+)", Pattern.CASE_INSENSITIVE);

    private TemplateHasher() {
    }

    public static boolean containsDomain(String body) {
        String normalized = MessageNormalizer.normalizeForAnalysis(body);
        if (normalized.isEmpty()) {
            return false;
        }
        return DOMAIN_PATTERN.matcher(normalized).find();
    }

    public static String extractDomain(String body) {
        String normalizedBody = MessageNormalizer.normalizeForAnalysis(body);
        if (normalizedBody.isEmpty()) {
            return "";
        }
        Matcher matcher = URL_DOMAIN_CAPTURE_PATTERN.matcher(normalizedBody);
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
        String canonical = MessageNormalizer.canonicalTemplateText(body);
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

    public static Set<String> tokenize(String canonical) {
        if (canonical == null || canonical.isEmpty()) {
            return java.util.Collections.emptySet();
        }
        Set<String> tokens = new HashSet<>();
        int len = canonical.length();
        int start = -1;
        for (int i = 0; i < len; i++) {
            char c = canonical.charAt(i);
            if (Character.isWhitespace(c)) {
                if (start >= 0) {
                    tokens.add(canonical.substring(start, i));
                    start = -1;
                }
            } else if (start < 0) {
                start = i;
            }
        }
        if (start >= 0) {
            tokens.add(canonical.substring(start));
        }
        return tokens;
    }

    public static double jaccardSimilarity(String canonicalA, String canonicalB) {
        if (canonicalA == null || canonicalB == null || canonicalA.isEmpty() || canonicalB.isEmpty()) {
            return 0.0d;
        }
        if (canonicalA.equals(canonicalB)) {
            return 1.0d;
        }
        return jaccardSimilarity(tokenize(canonicalA), tokenize(canonicalB));
    }

    public static double jaccardSimilarity(Set<String> tokensA, Set<String> tokensB) {
        if (tokensA == null || tokensB == null || tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0d;
        }
        Set<String> smaller = tokensA.size() <= tokensB.size() ? tokensA : tokensB;
        Set<String> larger = smaller == tokensA ? tokensB : tokensA;
        int intersection = 0;
        for (String t : smaller) {
            if (larger.contains(t)) {
                intersection++;
            }
        }
        int union = tokensA.size() + tokensB.size() - intersection;
        return union == 0 ? 0.0d : (double) intersection / (double) union;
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
