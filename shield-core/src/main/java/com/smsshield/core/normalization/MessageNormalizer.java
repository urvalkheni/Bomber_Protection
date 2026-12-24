package com.smsshield.core.normalization;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalizes SMS text for analysis without mutating original message content.
 * Applies bounded length limits, NFKC normalization, zero-width stripping,
 * and non-ASCII decimal digit folding.
 */
public final class MessageNormalizer {
    public static final int MAX_ANALYSIS_CHARS = 1024;

    private static final Pattern INVISIBLE_FORMAT_CHARS = Pattern.compile(
        "[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]"
    );

    private MessageNormalizer() {
    }

    public static String normalizeForAnalysis(String rawBody) {
        if (rawBody == null || rawBody.isEmpty()) {
            return "";
        }
        String bounded = rawBody.length() > MAX_ANALYSIS_CHARS
            ? rawBody.substring(0, MAX_ANALYSIS_CHARS)
            : rawBody;

        String nfkc = Normalizer.normalize(bounded, Normalizer.Form.NFKC);
        String stripped = INVISIBLE_FORMAT_CHARS.matcher(nfkc).replaceAll("");
        String foldedDigits = foldUnicodeDigits(stripped);
        return foldedDigits.replaceAll("\\s+", " ").trim();
    }

    public static String foldUnicodeDigits(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (Character.isDigit(cp)) {
                int digit = Character.digit(cp, 10);
                if (digit >= 0 && digit <= 9) {
                    sb.append((char) ('0' + digit));
                } else {
                    sb.appendCodePoint(cp);
                }
            } else {
                sb.appendCodePoint(cp);
            }
            i += charCount;
        }
        return sb.toString();
    }

    public static String canonicalTemplateText(String rawBody) {
        String normalized = normalizeForAnalysis(rawBody);
        if (normalized.isEmpty()) {
            return "empty";
        }
        String canonical = normalized.toLowerCase(Locale.US)
            .replaceAll("\\d", "")
            .replaceAll("\\s+", " ")
            .trim();
        return canonical.isEmpty() ? "empty" : canonical;
    }
}
