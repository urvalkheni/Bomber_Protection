package com.smsshield.core.model;

/**
 * Aggregated signal snapshot passed from detection analyzers into scoring and policy.
 */
public final class DetectionContext {
    public final String sender;
    public final String body;
    public final String cluster;
    public final String messageHash;
    public final String simContext;
    public final String serviceIdentity;
    public final String otpGroupKey;
    public final String campaignId;
    public final long nowMs;

    public final int globalCount60;
    public final int globalCount120;
    public final int clusterCount120;
    public final int templateCount120;
    public final int templateUniqueSenders;
    public final int uniqueSenders;
    public final double entropyBits;
    public final int totalEntropyEvents;
    public final double entropyRatio;

    public final int reputationRisk;
    public final boolean hasOtpToken;
    public final boolean hasDomain;
    public final boolean enterpriseSender;

    public final boolean trustedByWhitelist;
    public final boolean trustedByLearned;
    public final boolean trustedByContact;
    public final boolean trustedByKnownService;
    public final boolean trustedSender;
    public final boolean userRequestedOtp;
    public final int senderSuccessCount;
    public final int senderRecentCount;
    public final boolean behavioralTrustPromotion;

    public DetectionContext(
        String sender, String body, String cluster, String messageHash,
        String simContext, String serviceIdentity, String otpGroupKey, String campaignId, long nowMs,
        int globalCount60, int globalCount120, int clusterCount120,
        int templateCount120, int templateUniqueSenders,
        int uniqueSenders, double entropyBits, int totalEntropyEvents, double entropyRatio,
        int reputationRisk, boolean hasOtpToken, boolean hasDomain, boolean enterpriseSender,
        boolean trustedByWhitelist, boolean trustedByLearned, boolean trustedByContact,
        boolean trustedByKnownService, boolean userRequestedOtp,
        int senderSuccessCount, int senderRecentCount, boolean behavioralTrustPromotion
    ) {
        this.sender = sender;
        this.body = body;
        this.cluster = cluster;
        this.messageHash = messageHash;
        this.simContext = simContext;
        this.serviceIdentity = serviceIdentity;
        this.otpGroupKey = otpGroupKey;
        this.campaignId = campaignId;
        this.nowMs = nowMs;
        this.globalCount60 = globalCount60;
        this.globalCount120 = globalCount120;
        this.clusterCount120 = clusterCount120;
        this.templateCount120 = templateCount120;
        this.templateUniqueSenders = templateUniqueSenders;
        this.uniqueSenders = uniqueSenders;
        this.entropyBits = entropyBits;
        this.totalEntropyEvents = totalEntropyEvents;
        this.entropyRatio = entropyRatio;
        this.reputationRisk = reputationRisk;
        this.hasOtpToken = hasOtpToken;
        this.hasDomain = hasDomain;
        this.enterpriseSender = enterpriseSender;
        this.trustedByWhitelist = trustedByWhitelist;
        this.trustedByLearned = trustedByLearned;
        this.trustedByContact = trustedByContact;
        this.trustedByKnownService = trustedByKnownService;
        this.trustedSender = trustedByWhitelist || trustedByLearned || trustedByContact;
        this.userRequestedOtp = userRequestedOtp;
        this.senderSuccessCount = senderSuccessCount;
        this.senderRecentCount = senderRecentCount;
        this.behavioralTrustPromotion = behavioralTrustPromotion;
    }
}
