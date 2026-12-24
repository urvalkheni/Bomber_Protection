# Phase 10 Report — Adaptive Behavioral Intelligence

- **Phase:** `10 — Adaptive Behavioral Intelligence`
- **Branch:** `feat/adaptive-detection`
- **Starting Commit:** `3f206e3` (`feat/call-bombing-defense`)

## 1. Changes Implemented
- **`AnomalyDetector` (`shield-core/detection/AnomalyDetector.java`):**
  - Per-SIM (`simContext`) Exponential Moving Average (`emaRatePerMin`, `alpha = 0.15`) + Median Absolute Deviation (`madRatePerMin` over last `30` calm samples) with conservative cold-start (`MIN_SAMPLES_FOR_ADAPTATION = 10`).
  - Anti-poisoning: `recordOutcome(...)` ignores `ATTACK`, `LOCKDOWN`, `RECOVERY`, `campaignLockMode`, and `riskScore >= suspiciousScore` traffic.
  - Bounded `adaptiveRiskPoints` (`0..3`), 15-minute post-attack sensitivity boost, and auxiliary `isDeviceLocked()` signal (only when `hasOtpToken && currentCount60 >= 2`).
- **`ConfidenceScorer` (`shield-core/scoring/ConfidenceScorer.java`):**
  - Calibrated `0..99` confidence percentage + `ConfidenceBand` (`LOW`, `MEDIUM`, `HIGH`).
- **Config & Static Fallback (`DetectionConfig.java`):**
  - Bumped default config version to `"v4-adaptive-1"` and added `DetectionConfig.staticBaseline()` (`adaptiveEnabled = false`) for instant fallback.
- **Room v5 & Screen-Lock Signal (`app/`):**
  - Added `BehavioralBaselineEntity`/`Dao` (`behavioral_baselines`) and `MIGRATION_4_5` in `ShieldDatabase.java`.
  - Implemented `KeyguardManager.isKeyguardLocked()` in `ShieldEngine.AndroidTrustContextPort`.
- **Tests:** Added `AdaptiveDetectionTest.java` (4 tests) and `MIGRATION_4_5` verification in `AttackLogStoreAndDatabaseTest.java`.

## 2. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL` — all **29** pure-JVM tests passed).

## 3. Commit Status
- Committed on branch `feat/adaptive-detection` (not merged into `main`).
