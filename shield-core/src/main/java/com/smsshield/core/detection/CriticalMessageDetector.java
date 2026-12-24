package com.smsshield.core.detection;

import com.smsshield.core.normalization.MessageNormalizer;
import com.smsshield.core.normalization.TemplateHasher;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Detects critical financial and account-security SMS messages (including those
 * hidden inside an SMS-bombing smokescreen).
 */
public final class CriticalMessageDetector {
    public enum Category {
        NONE,
        ACCOUNT_DEBIT,
        ACCOUNT_CREDIT,
        UPI_COLLECT,
        SIM_SWAP,
        SECURITY_CHANGE
    }

    public enum Confidence {
        NONE,
        LOW,
        MEDIUM,
        HIGH
    }

    public static final class CriticalAssessment {
        public final boolean critical;
        public final Category category;
        public final Confidence confidence;
        public final String reason;
        public final boolean hasSuspiciousUrl;

        public CriticalAssessment(boolean critical, Category category, Confidence confidence,
                                  String reason, boolean hasSuspiciousUrl) {
            this.critical = critical;
            this.category = category;
            this.confidence = confidence;
            this.reason = reason == null ? "" : reason;
            this.hasSuspiciousUrl = hasSuspiciousUrl;
        }

        public static CriticalAssessment none() {
            return new CriticalAssessment(false, Category.NONE, Confidence.NONE, "none", false);
        }
    }

    private static final Pattern SIM_SWAP_PATTERN = Pattern.compile(
        "\\b(?:sim\\s*swap|sim\\s*upgrade|sim\\s*replacement|sim\\s*change|esim\\s*(?:activation|request|transfer))\\b",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SECURITY_CHANGE_PATTERN = Pattern.compile(
        "\\b(?:mpin|upi\\s*pin|password\\s*changed|pin\\s*changed|account\\s*recovery|new\\s*device\\s*login|suspicious\\s*login|unauthorized\\s*login)\\b",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern UPI_COLLECT_PATTERN = Pattern.compile(
        "\\b(?:collect\\s*request|upi\\s*mandate|autopay\\s*mandate|approve\\s*upi|payment\\s*request)\\b",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DEBIT_PATTERN = Pattern.compile(
        "(?:\\b(?:debited|withdrawn|spent|deducted)\\b|डेबिट|कटे)",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern CREDIT_PATTERN = Pattern.compile(
        "(?:\\b(?:credited|deposited)\\b|क्रेडिट)",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ACCOUNT_REF_PATTERN = Pattern.compile(
        "(?:\\b(?:a/c|acct|account|upi|vpa|card|bank|neft|imps|rtgs)\\b|\\bxx\\d{2,6}\\b|खाते)",
        Pattern.CASE_INSENSITIVE
    );

    public CriticalAssessment analyze(String rawBody) {
        String normalized = MessageNormalizer.normalizeForAnalysis(rawBody);
        if (normalized.isEmpty()) {
            return CriticalAssessment.none();
        }
        String lower = normalized.toLowerCase(Locale.US);
        boolean hasUrl = TemplateHasher.containsDomain(normalized);

        if (SIM_SWAP_PATTERN.matcher(lower).find()) {
            return new CriticalAssessment(
                true,
                Category.SIM_SWAP,
                Confidence.HIGH,
                "critical_sim_swap_signal",
                hasUrl
            );
        }

        if (SECURITY_CHANGE_PATTERN.matcher(lower).find()) {
            return new CriticalAssessment(
                true,
                Category.SECURITY_CHANGE,
                hasUrl ? Confidence.MEDIUM : Confidence.HIGH,
                hasUrl ? "critical_security_change_with_url" : "critical_security_change",
                hasUrl
            );
        }

        if (UPI_COLLECT_PATTERN.matcher(lower).find()) {
            return new CriticalAssessment(
                true,
                Category.UPI_COLLECT,
                Confidence.HIGH,
                hasUrl ? "critical_upi_collect_with_url" : "critical_upi_collect",
                hasUrl
            );
        }

        boolean hasAccountRef = ACCOUNT_REF_PATTERN.matcher(lower).find();
        if (hasAccountRef && DEBIT_PATTERN.matcher(lower).find()) {
            return new CriticalAssessment(
                true,
                Category.ACCOUNT_DEBIT,
                hasUrl ? Confidence.MEDIUM : Confidence.HIGH,
                hasUrl ? "critical_debit_alert_with_url" : "critical_debit_alert",
                hasUrl
            );
        }

        if (hasAccountRef && CREDIT_PATTERN.matcher(lower).find()) {
            return new CriticalAssessment(
                true,
                Category.ACCOUNT_CREDIT,
                hasUrl ? Confidence.LOW : Confidence.MEDIUM,
                hasUrl ? "critical_credit_alert_with_url" : "critical_credit_alert",
                hasUrl
            );
        }

        return CriticalAssessment.none();
    }
}
