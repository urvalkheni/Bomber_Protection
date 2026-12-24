package com.smsshield.bomberprotection;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.ContactsContract;
import android.telephony.PhoneNumberUtils;

import androidx.core.content.ContextCompat;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.engine.CoreShieldEngine;
import com.smsshield.core.model.ShieldDecision;
import com.smsshield.core.model.SmsEvent;
import com.smsshield.core.ports.CampaignRepository;
import com.smsshield.core.ports.ReputationRepository;
import com.smsshield.core.ports.TrustContextPort;

import java.util.Locale;
import java.util.Set;

/**
 * Android platform adapter delegating detection to the pure-Java {@link CoreShieldEngine}.
 */
public final class ShieldEngine {
    private static final CoreShieldEngine CORE_ENGINE = new CoreShieldEngine(DetectionConfig.defaults());

    private ShieldEngine() {
    }

    public enum EscalationLevel {
        NORMAL,
        SUSPICIOUS,
        ATTACK,
        LOCKDOWN
    }

    public enum Action {
        ALLOW,
        BLOCKED,
        SILENCED,
        QUARANTINED
    }

    public static final class Decision {
        public final Action action;
        public final String reason;
        public final EscalationLevel escalation;
        public final boolean panicMode;
        public final String cluster;
        public final String messageHash;
        public final String campaignId;

        public Decision(Action action, String reason, EscalationLevel escalation,
                        boolean panicMode, String cluster, String messageHash,
                        String campaignId) {
            this.action = action;
            this.reason = reason;
            this.escalation = escalation;
            this.panicMode = panicMode;
            this.cluster = cluster;
            this.messageHash = messageHash;
            this.campaignId = campaignId;
        }

        public boolean shouldSuppressDelivery() {
            return action != Action.ALLOW;
        }

        public static Decision allow(EscalationLevel escalation, boolean panicMode,
                                     String cluster, String messageHash, String campaignId) {
            return new Decision(Action.ALLOW, "allowed", escalation, panicMode, cluster, messageHash, campaignId);
        }

        public static Decision allowed(String reason, EscalationLevel escalation, boolean panicMode,
                                       String cluster, String messageHash, String campaignId) {
            return new Decision(Action.ALLOW, reason, escalation, panicMode, cluster, messageHash, campaignId);
        }

        public static Decision blocked(String reason, EscalationLevel escalation, boolean panicMode,
                                       String cluster, String messageHash, String campaignId) {
            return new Decision(Action.BLOCKED, reason, escalation, panicMode, cluster, messageHash, campaignId);
        }

        public static Decision silenced(String reason, EscalationLevel escalation, boolean panicMode,
                                        String cluster, String messageHash, String campaignId) {
            return new Decision(Action.SILENCED, reason, escalation, panicMode, cluster, messageHash, campaignId);
        }

        public static Decision quarantined(String reason, EscalationLevel escalation, boolean panicMode,
                                           String cluster, String messageHash, String campaignId) {
            return new Decision(Action.QUARANTINED, reason, escalation, panicMode, cluster, messageHash, campaignId);
        }
    }

    public static synchronized Decision evaluate(Context context, String sender, String body, long nowMs) {
        return evaluate(context, sender, body, "sim_unknown", nowMs);
    }

    public static synchronized Decision evaluate(Context context, String sender, String body,
                                                 String simContext, long nowMs) {
        Context appContext = context.getApplicationContext();
        ShieldDecision coreDecision = CORE_ENGINE.evaluate(
            new SmsEvent(sender, body, simContext, nowMs),
            new AndroidTrustContextPort(appContext),
            new AndroidReputationRepository(appContext),
            new AndroidCampaignRepository(appContext)
        );
        return toAndroidDecision(coreDecision);
    }

    public static EscalationLevel getCurrentEscalation() {
        return mapEscalation(CORE_ENGINE.getCurrentEscalation());
    }

    public static boolean isPanicModeActive() {
        return CORE_ENGINE.isPanicModeActive();
    }

    static synchronized void resetForTest() {
        CORE_ENGINE.reset();
    }

    private static Decision toAndroidDecision(ShieldDecision d) {
        return new Decision(
            mapAction(d.action),
            d.reason,
            mapEscalation(d.escalation),
            d.panicMode,
            d.cluster,
            d.messageHash,
            d.campaignId
        );
    }

    private static Action mapAction(ShieldDecision.Action action) {
        return Action.valueOf(action.name());
    }

    private static EscalationLevel mapEscalation(ShieldDecision.EscalationLevel level) {
        return EscalationLevel.valueOf(level.name());
    }

    private static final class AndroidTrustContextPort implements TrustContextPort {
        private final Context context;

        AndroidTrustContextPort(Context context) {
            this.context = context;
        }

        @Override
        public boolean isShieldOn() {
            return SettingsStore.isShieldOn(context);
        }

        @Override
        public boolean isContactsOnly() {
            return SettingsStore.isContactsOnly(context);
        }

        @Override
        public boolean isStrictPolicy() {
            return SettingsStore.isStrictPolicy(context);
        }

        @Override
        public boolean isWhitelisted(String sender) {
            Set<String> white = SettingsStore.getWhitelist(context);
            for (String w : white) {
                if (sendersMatch(sender, w)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean isLearnedTrustedSender(String sender) {
            Set<String> learned = SettingsStore.getLearnedTrustedSenders(context);
            for (String trustedSender : learned) {
                if (sendersMatch(sender, trustedSender)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean isContact(String sender) {
            if (sender == null || sender.isEmpty()) {
                return false;
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
                return false;
            }

            String normalized = PhoneNumberUtils.normalizeNumber(sender);
            if (normalized == null || normalized.isEmpty()) {
                normalized = sender;
            }

            String[] projection = new String[]{ContactsContract.PhoneLookup._ID};
            try (android.database.Cursor cursor = context.getContentResolver().query(
                android.net.Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, android.net.Uri.encode(normalized)),
                projection,
                null,
                null,
                null
            )) {
                return cursor != null && cursor.moveToFirst();
            } catch (Exception ignored) {
                return false;
            }
        }

        @Override
        public boolean sendersMatch(String left, String right) {
            if (left == null || right == null) {
                return false;
            }
            return PhoneNumberUtils.compare(left, right) || left.equalsIgnoreCase(right);
        }

        @Override
        public boolean isExpectOtpWindowActive(long nowMs, String serviceIdentity) {
            return SettingsStore.isExpectOtpWindowActive(context, nowMs, serviceIdentity);
        }

        @Override
        public int getExpectOtpMaxMessages() {
            return SettingsStore.getExpectOtpMaxMessages(context);
        }

        @Override
        public int getSenderSuccessCount(String sender) {
            return SettingsStore.getSenderSuccessCount(context, sender);
        }

        @Override
        public int incrementSenderSuccessCount(String sender) {
            return SettingsStore.incrementSenderSuccessCount(context, sender);
        }

        @Override
        public void addLearnedTrustedSender(String sender) {
            SettingsStore.addLearnedTrustedSender(context, sender);
        }

        @Override
        public void clearSenderSuccessCount(String sender) {
            SettingsStore.clearSenderSuccessCount(context, sender);
        }

        @Override
        public long getLockdownMinutes() {
            return SettingsStore.getLockdownMinutes(context);
        }

        @Override
        public long getLockdownUntilMs() {
            return SettingsStore.getLockdownUntilMs(context);
        }

        @Override
        public void setLockdownUntilMs(long untilMs) {
            SettingsStore.setLockdownUntilMs(context, untilMs);
        }

        @Override
        public long getAttackCooldownMs() {
            return SettingsStore.getAttackCooldownMs(context);
        }

        @Override
        public boolean isMiuiHyperOsDevice() {
            String brand = Build.BRAND == null ? "" : Build.BRAND.toLowerCase(Locale.US);
            String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase(Locale.US);
            return brand.contains("xiaomi")
                || brand.contains("redmi")
                || brand.contains("poco")
                || manufacturer.contains("xiaomi");
        }
    }

    private static final class AndroidReputationRepository implements ReputationRepository {
        private final Context context;

        AndroidReputationRepository(Context context) {
            this.context = context;
        }

        @Override
        public int loadClusterRisk(String cluster) {
            SenderClusterReputationEntity entity = ShieldDatabase.get(context)
                .senderClusterReputationDao()
                .byCluster(cluster);

            if (entity == null || entity.totalCount < 5) {
                return 0;
            }

            double suspiciousRatio = (double) (entity.blockedCount + entity.silencedCount + entity.quarantinedCount)
                / (double) entity.totalCount;

            if (suspiciousRatio >= 0.7d) {
                return 3;
            }
            if (suspiciousRatio >= 0.45d) {
                return 2;
            }
            if (suspiciousRatio >= 0.3d) {
                return 1;
            }
            return 0;
        }

        @Override
        public void recordDecision(String cluster, ShieldDecision.Action action, long nowMs) {
            SenderClusterReputationDao dao = ShieldDatabase.get(context).senderClusterReputationDao();
            SenderClusterReputationEntity entity = dao.byCluster(cluster);
            if (entity == null) {
                entity = new SenderClusterReputationEntity(cluster, 0, 0, 0, 0, nowMs);
            }

            entity.totalCount += 1;
            entity.lastSeenMs = nowMs;
            if (action == ShieldDecision.Action.BLOCKED) {
                entity.blockedCount += 1;
            } else if (action == ShieldDecision.Action.SILENCED) {
                entity.silencedCount += 1;
            } else if (action == ShieldDecision.Action.QUARANTINED) {
                entity.quarantinedCount += 1;
            }
            dao.upsert(entity);
        }
    }

    private static final class AndroidCampaignRepository implements CampaignRepository {
        private final Context context;

        AndroidCampaignRepository(Context context) {
            this.context = context;
        }

        @Override
        public void recordCampaign(String campaignId, String messageHash, String cluster,
                                   ShieldDecision.EscalationLevel escalation, int uniqueSenderCount, long nowMs) {
            CampaignFingerprintDao dao = ShieldDatabase.get(context).campaignFingerprintDao();
            CampaignFingerprintEntity entity = dao.byCampaignId(campaignId);
            if (entity == null) {
                entity = new CampaignFingerprintEntity(
                    campaignId,
                    messageHash,
                    cluster,
                    escalation.name(),
                    nowMs,
                    nowMs,
                    0,
                    uniqueSenderCount
                );
            }

            entity.lastSeenMs = nowMs;
            entity.totalCount += 1;
            entity.uniqueSenderCount = Math.max(entity.uniqueSenderCount, uniqueSenderCount);
            if (escalation.ordinal() > EscalationLevel.valueOf(entity.highestEscalation).ordinal()) {
                entity.highestEscalation = escalation.name();
            }
            if (entity.topCluster.equals("UNKNOWN") && !cluster.equals("UNKNOWN")) {
                entity.topCluster = cluster;
            }
            dao.upsert(entity);
        }
    }
}
