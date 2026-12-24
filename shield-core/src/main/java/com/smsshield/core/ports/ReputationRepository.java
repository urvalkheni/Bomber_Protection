package com.smsshield.core.ports;

import com.smsshield.core.model.ShieldDecision;

/**
 * Port for reading and updating historical sender-cluster reputation.
 */
public interface ReputationRepository {
    int loadClusterRisk(String cluster);

    void recordDecision(String cluster, ShieldDecision.Action action, long nowMs);
}
