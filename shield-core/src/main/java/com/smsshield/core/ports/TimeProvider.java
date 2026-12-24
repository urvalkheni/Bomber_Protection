package com.smsshield.core.ports;

/**
 * Abstraction over wall-clock or monotonic time for deterministic testing.
 */
public interface TimeProvider {
    long nowMs();
}
