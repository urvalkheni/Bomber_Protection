package com.smsshield.core.ports;

import com.smsshield.core.model.ShieldDecision;

/**
 * Port for recording campaign fingerprint observations.
 */
public interface CampaignRepository {
    void recordCampaign(String campaignId, String messageHash, String cluster,
                        ShieldDecision.EscalationLevel escalation, int uniqueSenderCount, long nowMs);
}
