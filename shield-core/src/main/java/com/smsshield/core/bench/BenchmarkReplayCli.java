package com.smsshield.core.bench;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure-JVM offline benchmark replay CLI for {@link CoreShieldEngine}.
 * Reads TSV lines: timestamp_ms \t sender \t sim_context \t body \t expected_label
 * Outputs TSV lines: expected_label \t action \t reason \t escalation \t critical_alert \t latency_ns
 */
public final class BenchmarkReplayCli {
    private BenchmarkReplayCli() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Usage: BenchmarkReplayCli <tsv_path> [adaptive|static]");
            System.exit(2);
        }
        String tsvPath = args[0];
        String mode = args.length < 2 ? "adaptive" : args[1].toLowerCase();
        DetectionConfig config = switch (mode) {
            case "static" -> DetectionConfig.staticBaseline();
            case "ablate_no_campaign_lock" -> DetectionConfig.withoutCampaignLock();
            case "ablate_no_near_template" -> DetectionConfig.withoutNearTemplate();
            case "ablate_no_cluster_thresholds" -> DetectionConfig.withoutClusterThresholds();
            default -> DetectionConfig.defaults();
        };
        CoreShieldEngine engine = new CoreShieldEngine(config);
        BenchTrustPort trustPort = new BenchTrustPort();
        BenchRepRepo repRepo = new BenchRepRepo();
        BenchCampRepo campRepo = new BenchCampRepo();

        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(new FileInputStream(tsvPath), StandardCharsets.UTF_8)
        )) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#") || line.startsWith("timestamp_ms\t")) {
                    continue;
                }
                String[] cols = line.split("\t", -1);
                if (cols.length < 5) {
                    continue;
                }
                long ts = Long.parseLong(cols[0].trim());
                String sender = cols[1];
                String simContext = cols[2];
                String body = cols[3];
                String expected = cols[4].trim();

                long startNs = System.nanoTime();
                ShieldDecision decision = engine.evaluate(
                    new SmsEvent(sender, body, simContext, ts),
                    trustPort,
                    repRepo,
                    campRepo
                );
                long elapsedNs = System.nanoTime() - startNs;

                System.out.println(
                    expected + "\t"
                        + decision.action.name() + "\t"
                        + decision.reason + "\t"
                        + decision.escalation.name() + "\t"
                        + decision.criticalAlert + "\t"
                        + elapsedNs
                );
            }
        }
    }

    private static final class BenchTrustPort implements TrustContextPort {
        long lockdownUntilMs = 0L;
        final Set<String> learned = new HashSet<>();
        final Map<String, Integer> counts = new HashMap<>();
        final Map<String, Long> lastSuccess = new HashMap<>();

        @Override public boolean isShieldOn() { return true; }
        @Override public boolean isContactsOnly() { return false; }
        @Override public boolean isStrictPolicy() { return true; }
        @Override public boolean isWhitelisted(String s) { return false; }
        @Override public boolean isLearnedTrustedSender(String s) { return learned.contains(s); }
        @Override public boolean isContact(String s) { return false; }
        @Override public boolean sendersMatch(String l, String r) { return l != null && l.equalsIgnoreCase(r); }
        @Override public boolean isExpectOtpWindowActive(long nowMs, String svc) { return false; }
        @Override public int getExpectOtpMaxMessages() { return 2; }
        @Override public int getSenderSuccessCount(String s) { return counts.getOrDefault(s, 0); }
        @Override public int incrementSenderSuccessCount(String s) { int n = getSenderSuccessCount(s) + 1; counts.put(s, n); return n; }
        @Override public void addLearnedTrustedSender(String s) { learned.add(s); }
        @Override public void clearSenderSuccessCount(String s) { counts.remove(s); lastSuccess.remove(s); }
        @Override public long getSenderLastSuccessMs(String s) { return lastSuccess.getOrDefault(s, 0L); }
        @Override public void setSenderLastSuccessMs(String s, long nowMs) { lastSuccess.put(s, nowMs); }
        @Override public void revokeLearnedTrustedSender(String s) { learned.remove(s); }
        @Override public long getLockdownMinutes() { return 5L; }
        @Override public long getLockdownUntilMs() { return lockdownUntilMs; }
        @Override public void setLockdownUntilMs(long untilMs) { lockdownUntilMs = untilMs; }
        @Override public long getAttackCooldownMs() { return 180_000L; }
        @Override public boolean isMiuiHyperOsDevice() { return false; }
    }

    private static final class BenchRepRepo implements ReputationRepository {
        @Override public int loadClusterRisk(String cluster) { return 0; }
        @Override public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {}
    }

    private static final class BenchCampRepo implements CampaignRepository {
        @Override public void recordCampaign(String id, String hash, String cluster, ShieldDecision.EscalationLevel esc, int count, long now) {}
    }
}
