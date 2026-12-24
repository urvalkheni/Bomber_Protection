# Phase 05 Report — Persistent State & Crash Recovery

- **Phase:** `05 — Persistent State & Crash Recovery`
- **Branch:** `feat/persistent-engine-state`
- **Starting Commit:** `cc31b71` (`refactor/shield-core`)

## 1. Confirmed Issues Addressed
- `F-005`: Sliding windows, OTP groups, and `currentEscalation` were purely in-memory and lost on process death.
- `F-009` (partial): Added wall-clock backward-jump (`> 60s`) and stale-offline-gap (`> 24h`) safety resets to prevent permanent stale lockouts.

## 2. Changes Implemented
- **`shield-core` Persistence & `RECOVERY` State:**
  - Added `RECOVERY` to `ShieldDecision.EscalationLevel` and `recoveryWindowMs = 120_000L` to `DetectionConfig`.
  - Updated `EscalationPolicy` with `ATTACK`/`LOCKDOWN` → `RECOVERY` → `NORMAL` hysteresis and `restoreState(...)`.
  - Added `EngineStateSnapshot` (versioned schema v1, privacy-preserving: no SMS bodies/OTPs) and `StateRepository` port.
  - Updated `OtpGroupManager` (`exportGroups`/`restoreGroups`) and `CoreShieldEngine` (`hydrateIfNeeded`, `persistStateSafely`, `handleClockOrOfflineJump`, corrupted-state fallback).
- **Room v3 & Delivery Journal (`app/`):**
  - Added `EngineStateEntity`/`Dao`, `RecentEventEntity`/`Dao` (indexed on `timestampMs`, bounded 200), and `DeliveryRecordEntity`/`Dao` (indexed on `status`, `createdAtMs`, bounded 500).
  - Bumped `ShieldDatabase` to `version = 3` with explicit `MIGRATION_2_3`.
  - Implemented `AndroidStateRepository` in `ShieldEngine.java`.
  - Added `PENDING` → `DELIVERED`/`SUPPRESSED`/`FAILED_OPEN` journaling and idempotent `reconcilePendingDeliveries()` in `SmsDeliveryCoordinator.java` (invoked on `MainActivity.refreshStats()`).
- **Tests:**
  - Added `shield-core/src/test/java/com/smsshield/core/PersistentStateRecoveryTest.java` (4 tests).
  - Extended `AttackLogStoreAndDatabaseTest` (`MIGRATION_2_3` verification) and `SmsReceiverAndLifecycleTest` (idempotent pending delivery reconciliation).

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (all 8 pure-JVM tests in `CoreShieldEngineTest` + `PersistentStateRecoveryTest` passed).
- `:app` Room/Robolectric tests: Pending CI runner (`ANDROID_HOME` not installed locally).

## 4. Commit Status
- Committed on branch `feat/persistent-engine-state` (not merged into `main`).
