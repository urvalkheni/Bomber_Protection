# Regression Test Results (Phase 18)

- **`./gradlew :shield-core:test --no-daemon`:** **PASS** (`BUILD SUCCESSFUL in 5s`)
  - `CoreShieldEngineTest`: 4/4 passed
  - `PersistentStateRecoveryTest`: 4/4 passed
  - `NormalizationAndDetectionTest`: 6/6 passed
  - `OtpAndTrustPolicyTest`: 4/4 passed
  - `CriticalMessageDetectorTest`: 3/3 passed
  - `CallScreeningPolicyTest`: 4/4 passed
  - `AdaptiveDetectionTest`: 4/4 passed
  - `CampaignForensicsTest`: 2/2 passed
  - `SecurityHardeningTest`: 2/2 passed
  - `CompanionProtectionPolicyTest`: 3/3 passed
  - **Total Pure-JVM:** **36 / 36 passed**
- **`./gradlew testDebugUnitTest` (`:app` Robolectric & Room migration tests):** **Pending CI runner** (`ANDROID_HOME` Android SDK not installed on this host).
