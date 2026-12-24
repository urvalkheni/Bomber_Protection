# 07 — Testing and Benchmark Plan

## 1. Current Baseline
- **Unit tests (`app/src/test/`):** 0 files (missing).
- **Instrumentation tests (`app/src/androidTest/`):** 0 files (missing).
- **Gradle Wrapper:** Missing (`gradle` CLI not available in current Linux environment; `build_log.txt` shows prior Windows failure).

## 2. Planned Test Suites (Phases 01–02 & 15)
1. **Pure-JVM Detection Tests (`shield-core` / `ShieldEngine`):**
   - Normal traffic & tower-reconnect burst (2–3 legitimate SMS).
   - Rotating-sender DLT flood (`VM-*`, `JK-*`, `BZ-*` with same digit-stripped template).
   - `Expect OTP` global and service-scoped window overrides.
   - Fraud-smokescreen alert (bank debit/SIM-swap arriving during `ATTACK`/`LOCKDOWN`).
   - Property-based determinism & monotonicity checks.
2. **Room Migration & DAO Tests:** Verify `MIGRATION_1_2` and future `2→3` migrations with `MigrationTestHelper`.
3. **Android Lifecycle & Receiver Tests (Robolectric):** Verify `ALLOW` inbox insertion, duplicate prevention, `goAsync()` bounded queue overflow (fail-open), and `restoreQuarantined` idempotency.
4. **Python Simulation Harness (`tools/simulation/`):** Replay synthetic 150–1,000 message scenarios locally (never sending real SMS) to measure recall, false-positive rate, and P95 latency (`< 10 ms` target).
