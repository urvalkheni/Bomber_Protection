# Requirements Traceability Matrix

| Phase | Scope | Verification Status |
| :---: | :--- | :--- |
| 00 | Baseline Audit (`Audit/`) | Verified (source inspection) |
| 01 | Gradle 8.7 Wrapper, `libs.versions.toml`, CI, `verify_permissions.sh` | Verified (`./gradlew projects`, `aapt2` script) |
| 02 | Robolectric/Room/Mockito test suite + JaCoCo | Configured; `:app:testDebugUnitTest` pending CI `ANDROID_HOME` |
| 03 | `ALLOW` inbox write, notifications, `goAsync()`, scoped listener, no `allowMainThreadQueries()` | Verified (source inspection); Robolectric pending CI |
| 04 | Pure-Java `shield-core` extraction | Verified (`:shield-core:test` on JVM) |
| 05 | `RECOVERY` hysteresis, `StateRepository`, Room v3 `MIGRATION_2_3`, delivery journal | Verified (`PersistentStateRecoveryTest` on JVM; Room migration pending CI) |
| 06 | NFKC, zero-width strip, digit folding, DLT `-[STPG]`, Jaccard, `TrustScorer` fix | Verified (`NormalizationAndDetectionTest` on JVM) |
| 07 | Anti-poisoning `TrustPolicy`, concurrent OTP protection, `OtpClassifier` | Verified (`OtpAndTrustPolicyTest` on JVM) |
| 08 | `CriticalMessageDetector`, `FraudAlertNotifier`, `ReportingHelper` | Verified (`CriticalMessageDetectorTest` on JVM) |
| 09 | `CallScreeningPolicy`, `ShieldCallScreeningService`, Room v4 `call_events` | Verified (`CallScreeningPolicyTest` on JVM; service pending device) |
| 10 | `AnomalyDetector` (EMA+MAD), `ConfidenceScorer`, Room v5 `behavioral_baselines` | Verified (`AdaptiveDetectionTest` on JVM) |
| 11 | `SensitiveDataRedactor`, `CampaignIncidentTracker`, Room v6, safe exports | Verified (`CampaignForensicsTest` on JVM) |
| 12 | `allowBackup=false`, `FileProvider`, `QuarantineCrypto`, `PrivacyPolicyManager`, `ShieldLogger` | Verified (`SecurityHardeningTest` + manifest inspection) |
| 13 | `CompanionProtectionPolicy`, `DeviceCapabilityDiagnostics`, `DEVICE_COMPATIBILITY_MATRIX.md` | Verified (`CompanionProtectionPolicyTest` on JVM; OEMs pending device) |
| 14 | `SmsSender`, `ComposeSmsActivity`, `InboxActivity`, `ConversationActivity`, `SettingsActivity`, `ShieldTileService` | Verified (source inspection); UI build pending CI |
| 15 | Synthetic generator, validator, `BenchmarkReplayCli`, measured reports | Verified (live Python + JVM execution) |
| 16 | Competitor evaluation (`COMPETITOR_EVALUATION.md`) | Verified (live Python + JVM execution) |
| 17 | Isolated ML experiment (`ML_EXPERIMENT_REPORT.md`) | Verified (live scikit-learn execution) |
