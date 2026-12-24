package com.smsshield.core.scoring;

import com.smsshield.core.config.DetectionConfig;
import com.smsshield.core.model.DetectionContext;

/**
 * Computes deterministic risk score from burst, template, entropy, and reputation signals.
 */
public final class RiskScorer {
    public int computeRiskScore(DetectionContext ctx, DetectionConfig config) {
        int score = ctx.reputationRisk;

        if (ctx.globalCount60 >= config.suspiciousLimit60s) {
            score += 2;
        }
        if (ctx.globalCount120 >= config.attackLimit120s) {
            score += 3;
        }
        if (ctx.clusterCount120 >= config.clusterAttack120s) {
            score += 3;
        } else if (ctx.clusterCount120 >= config.clusterSuspicious60s) {
            score += 1;
        }

        if (ctx.templateCount120 >= 3) {
            score += 2;
        }
        if (ctx.templateCount120 >= 5) {
            score += 2;
        }
        if (ctx.templateUniqueSenders >= 3) {
            score += 2;
        }

        if (ctx.uniqueSenders >= 5) {
            score += 2;
        }
        if (ctx.uniqueSenders >= 8) {
            score += 2;
        }
        if (ctx.entropyBits >= 2.2d) {
            score += 2;
        }
        if (ctx.entropyBits >= 2.8d) {
            score += 1;
        }
        if (ctx.totalEntropyEvents > 5 && ctx.entropyRatio > 0.70d) {
            score += 2;
        }

        if (ctx.enterpriseSender && ctx.hasOtpToken) {
            score += 1;
        }
        if (ctx.hasOtpToken && !ctx.hasDomain) {
            score += 1;
        }
        return score;
    }
}
