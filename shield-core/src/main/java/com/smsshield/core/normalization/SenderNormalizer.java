package com.smsshield.core.normalization;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Normalizes sender IDs, clusters, enterprise DLT patterns, and service identities.
 */
public final class SenderNormalizer {
    private static final Pattern ENTERPRISE_PATTERN = Pattern.compile("^[A-Z]{2}-[A-Z0-9]+$");

    private static final Set<String> TRUSTED_SERVICE_TOKENS = new HashSet<>(Arrays.asList(
        "HDFC", "SBI", "ICICI", "AXIS", "KOTAK", "PNB", "BOB", "IDFC", "CANARA", "YESBNK",
        "UNIONB", "INDUSB", "AUBANK", "PAYTM", "PHONEPE", "BHIM", "GPAY", "AMZN", "AMAZON",
        "FLIPKART", "MYNTRA", "MEESHO", "SWIGGY", "ZOMATO", "OLA", "UBER", "AIRTEL", "JIO",
        "VI", "BSNL", "TATAPLAY", "GOOGL", "GOOGLE", "META", "WHATSAPP", "TELEGRAM", "APPLE",
        "MSFT", "MICROSOFT", "AMAZN", "NETFLIX", "ADOBE", "PAYPAL", "STRIPE", "GITHUB",
        "LINKEDIN", "INSTAGRAM", "FACEBOOK"
    ));

    private SenderNormalizer() {
    }

    public static String clusterKey(String sender) {
        if (sender == null || sender.isEmpty()) {
            return "UNKNOWN";
        }
        String upper = sender.toUpperCase(Locale.US).trim();
        int dash = upper.indexOf('-');
        if (dash > 0) {
            String head = upper.substring(0, dash).replaceAll("[^A-Z]", "");
            if (!head.isEmpty()) {
                return head;
            }
        }
        String letters = upper.replaceAll("[^A-Z]", "");
        if (!letters.isEmpty()) {
            return letters.substring(0, Math.min(3, letters.length()));
        }
        if (upper.matches("^[0-9+]+$")) {
            return "NUMERIC";
        }
        return "UNKNOWN";
    }

    public static boolean isEnterpriseSenderFormat(String sender) {
        if (sender == null || sender.isEmpty()) {
            return false;
        }
        return ENTERPRISE_PATTERN.matcher(sender.toUpperCase(Locale.US)).matches();
    }

    public static boolean isKnownServiceSender(String sender, String cluster) {
        return !extractKnownServiceToken(sender, cluster).isEmpty();
    }

    public static String extractKnownServiceToken(String sender, String cluster) {
        String normalizedSender = normalizeSenderToken(sender);
        String normalizedCluster = normalizeSenderToken(cluster);
        for (String token : TRUSTED_SERVICE_TOKENS) {
            if (normalizedSender.contains(token) || normalizedCluster.contains(token)) {
                return token;
            }
        }
        return "";
    }

    public static String resolveServiceIdentity(String body, String sender, String cluster) {
        String domain = TemplateHasher.extractDomain(body);
        if (!domain.isEmpty()) {
            return domain;
        }
        String token = extractKnownServiceToken(sender, cluster);
        if (!token.isEmpty()) {
            return token.toLowerCase(Locale.US);
        }
        String normalizedCluster = normalizeSenderToken(cluster);
        if (!normalizedCluster.isEmpty()) {
            return normalizedCluster.toLowerCase(Locale.US);
        }
        String normalizedSender = normalizeSenderToken(sender);
        if (!normalizedSender.isEmpty()) {
            return normalizedSender.toLowerCase(Locale.US);
        }
        return "unknown";
    }

    public static String normalizeSenderToken(String value) {
        if (value == null) {
            return "";
        }
        return value.toUpperCase(Locale.US).replaceAll("[^A-Z0-9]", "");
    }
}
