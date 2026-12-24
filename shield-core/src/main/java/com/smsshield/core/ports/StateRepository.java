package com.smsshield.core.ports;

import com.smsshield.core.state.EngineStateSnapshot;

/**
 * Port for persisting and restoring {@code CoreShieldEngine} state across process death.
 */
public interface StateRepository {
    EngineStateSnapshot loadState();

    void saveState(EngineStateSnapshot snapshot);
}
