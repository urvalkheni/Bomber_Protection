package com.smsshield.core.scoring;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.DetectionContext;

/**
 * Computes deterministic trust score from contacts, whitelist, service identity, and intent signals.
 */
public final class TrustScorer {
    public int computeTrustScore(DetectionContext ctx, DetectionConfig config) {
        int score = 0;

        if (ctx.trustedByWhitelist) {
            score += 45;
        }
        if (ctx.trustedByLearned) {
            score += 35;
        }
        if (ctx.trustedByContact) {
            score += 30;
        }
        if (ctx.trustedByKnownService) {
            score += 25;
        }
        if (ctx.userRequestedOtp) {
            score += 35;
        }
        if (ctx.hasDomain) {
            score += 10;
        }
        if (ctx.hasOtpToken && ctx.globalCount60 <= 2) {
            score += 8;
        }
        if (ctx.senderSuccessCount >= 1 && ctx.senderRecentCount <= 2) {
            score += 6;
        }
        if (ctx.behavioralTrustPromotion) {
            score += 20;
        }

        if (ctx.templateCount120 >= 5) {
            score -= 30;
        } else if (ctx.templateCount120 >= 3) {
            score -= 15;
        }

        if (ctx.clusterCount120 >= config.clusterAttack120s) {
            score -= 25;
        } else if (ctx.clusterCount120 >= config.clusterSuspicious60s) {
            score -= 12;
        }

        if (ctx.totalEntropyEvents > 5 && ctx.entropyRatio > 0.70d) {
            score -= 20;
        }
        if (ctx.reputationRisk >= 2) {
            score -= 15;
        }
        return score;
    }
}
