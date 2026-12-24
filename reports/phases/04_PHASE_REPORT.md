# Phase 04 Report — Modular Architecture & Shield Core

- **Phase:** `04 — Modular Architecture & Shield Core`
- **Branch:** `refactor/shield-core`
- **Starting Commit:** `237880b` (`fix/sms-delivery-reliability`)

## 1. Existing Implementation Discovered
- All detection, normalization, OTP selection, escalation, and Android `Context`/`Room`/`ContactsContract` logic lived inside a single 1,240-line `ShieldEngine.java` in `:app`.

## 2. Changes Implemented
- **New `shield-core` Gradle Module (`settings.gradle`, `shield-core/build.gradle`, `app/build.gradle`):**
  - Pure Java 17 `java-library` with zero Android dependencies (`app` depends on `:shield-core`; no circular dependencies).
- **Extracted 10 `shield-core` Packages (`shield-core/src/main/java/com/smsshield/core/`):**
  - `config/DetectionConfig.java`
  - `model/`: `SmsEvent`, `ShieldDecision`, `DetectionContext`
  - `ports/`: `TrustContextPort`, `ReputationRepository`, `CampaignRepository`, `TimeProvider`
  - `normalization/`: `SenderNormalizer`, `TemplateHasher`
  - `state/`: `SlidingWindow`
  - `detection/`: `BurstDetector`, `EntropyAnalyzer`, `SenderAnalyzer`, `TemplateAnalyzer`, `CampaignDetector`
  - `otp/`: `OtpClassifier`, `OtpGroupManager`, `PrimaryOtpSelector`
  - `scoring/`: `RiskScorer`, `TrustScorer`
  - `policy/`: `EscalationPolicy`, `DecisionPolicy`
  - `engine/`: `CoreShieldEngine`
- **Thin Android Adapter (`app/src/main/java/com/smsshield/bomberprotection/ShieldEngine.java`):**
  - Preserved `ShieldEngine`'s exact public API (`evaluate`, `Decision`, `Action`, `EscalationLevel`, `getCurrentEscalation`, `isPanicModeActive`, `resetForTest`) while delegating to `CoreShieldEngine`.
- **Pure-JVM Tests & CI:**
  - Added `shield-core/src/test/java/com/smsshield/core/CoreShieldEngineTest.java` (4 tests).
  - Updated `.github/workflows/android-ci.yml` to run `./gradlew :shield-core:test --no-daemon`.
  - Added `docs/architecture/ARCHITECTURE.md`.

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** — `BUILD SUCCESSFUL in 7s` (4/4 pure-JVM tests passed on Java 17).
  - Characterization insight uncovered by running `CoreShieldEngineTest`: cross-prefix DLT senders (`VM-`, `JK-`, `BZ-`, ...) form separate `serviceIdentity` groups until `CAMPAIGN_LOCK_MIN_EVENTS` (7) triggers `campaignLockMode` (quarantining 5/12 in that fixture); updated `CoreShieldEngineTest` and `ShieldEngineCharacterizationTest` to assert this exact V2 behavior without altering thresholds.
- `:app` Android compilation/Robolectric tests: Pending CI runner (`ANDROID_HOME` not installed locally).

## 4. Remaining Limitations
- Moving existing `:app` classes into `ui/`, `platform/`, `data/` subpackages is deferred until `:app` compiles in an environment with Android SDK so package-private visibility can be verified by `javac`.

## 5. Commit Status
- Committed on branch `refactor/shield-core` (not merged into `main`).
