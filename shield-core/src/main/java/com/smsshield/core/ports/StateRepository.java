package com.smsshield.core.ports;

import com.smsshield.core.detection.AnomalyDetector.SimBaseline;
import com.smsshield.core.state.EngineStateSnapshot;

/**
 * Port for persisting and restoring {@code CoreShieldEngine} state across process death.
 */
public interface StateRepository {
    EngineStateSnapshot loadState();

    void saveState(EngineStateSnapshot snapshot);

    default SimBaseline loadBaseline(String simContext) {
        return null;
    }

    default void saveBaseline(SimBaseline baseline) {}
}
