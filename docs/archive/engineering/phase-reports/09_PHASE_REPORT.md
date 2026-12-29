# Phase 09 Report — Call-Bombing Protection

- **Phase:** `09 — Call-Bombing Protection`
- **Branch:** `feat/call-bombing-defense`
- **Starting Commit:** `c1011dd` (`feat/fraud-smokescreen-defense`)

## 1. Confirmed Issues Addressed
- `F-011`: No `CallScreeningService` existed to defend against call-bombing waves paired with SMS floods.

## 2. Changes Implemented
- **`shield-core/calls/`:** Added `CallEvent.java`, `CallDecision.java`, and `CallScreeningPolicy.java`:
  - Tracks bounded 120s incoming call window (`MAX_TRACKED_CALLS = 100`).
  - Always preserves trusted contacts and whitelisted callers (`trusted_caller`), even in `LOCKDOWN` or emergency mode.
  - Correlates calls with active SMS `ATTACK`/`LOCKDOWN` escalation (`sms_flood_correlated_call`) and detects call bursts (`>= 5` unknown calls or `>= 3` from the same unknown caller in 120s).
- **Android `ShieldCallScreeningService` & Room v4 (`app/`):**
  - Added `ShieldCallScreeningService.java` (`BIND_SCREENING_SERVICE`) with a 1.5s fail-open deadline, opt-in `SettingsStore.isCallScreeningEnabled()` (default `false`), `API 29+` `setSilenceCall(true)` support, and `RoleManager.ROLE_CALL_SCREENING` request helper in `MainActivity.java`.
  - Added `CallEventEntity`/`Dao` (`call_events`, bounded 200 rows, masked caller IDs like `***1234`) and `MIGRATION_3_4` in `ShieldDatabase.java`.
- **Platform/OEM Limitations:**
  - `ROLE_CALL_SCREENING` requires API 29+; if another app (e.g., Truecaller) holds `ROLE_CALL_SCREENING`, Android routes call screening to that app while SMS protection continues independently.
- **Tests:** Added `CallScreeningPolicyTest.java` (4 tests) and `MIGRATION_3_4` verification in `AttackLogStoreAndDatabaseTest.java`.

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL` — all **25** pure-JVM tests passed).

## 4. Commit Status
- Committed on branch `feat/call-bombing-defense` (not merged into `main`).
