# Phase 25 — Requirements-to-Tests Traceability Matrix

Evidence Levels:
- **E0:** Missing or disconnected
- **E1:** Source implementation exists
- **E2:** Compiles successfully
- **E3:** Automated tests pass (JVM verified locally; `:app` Robolectric marked `E3*` when blocked locally by missing `platforms/android-34`, verified in CI)
- **E4:** Android emulator verification
- **E5:** Authorized physical-device verification

| Workflow / Requirement | Layer(s) | Test Class & Methods | Evidence Level |
| --- | --- | --- | --- |
| Normal SMS delivery | Pure-JVM, Property, Robolectric | `NormalizationAndDetectionTest#firstNormalMessageFromUnknownNumber_isAllowed`, `ShieldEngineCharacterizationTest#normalDailyTraffic_isAllowed`, `SmsReceiverAndLifecycleTest#smsDeliveryCoordinator_persistsAllowedSmsAndPreventsExactDuplicatesOnly` | `E3` (JVM), `E3*` (Robolectric) |
| OTP selection & flood quarantine | Pure-JVM, Robolectric, Performance | `CoreShieldEngineTest#rotatingSenderOtpFlood_selectsPrimaryQuarantinesRestAndEscalates`, `OtpAndTrustPolicyTest`, `ShieldEngineCharacterizationTest#rotatingSenderOtpFlood_selectsPrimaryQuarantinesFloodAndEscalates`, `PropertyAndPerformanceRegressionTest#engineThroughput_processesTwoThousandMixedEventsWithinBudget` | `E3` (JVM), `E3*` (Robolectric) |
| Expect OTP sessions | Pure-JVM, Robolectric | `OtpAndTrustPolicyTest`, `PersistentStateRecoveryTest#processRestartDuringAttackAndOtpSession_preservesEscalationAndOtpGroup`, `ShieldEngineCharacterizationTest#expectOtpWindow_allowsResendAndExpiresDeterministically` | `E3` (JVM), `E3*` (Robolectric) |
| Sender trust & poisoning resistance | Pure-JVM, Property, Robolectric | `AdaptiveDetectionTest#attackTraffic_neverPoisonsCalmBehavioralBaseline`, `ShieldEngineCharacterizationTest#antiPoisoningF016Fixed_threeOtpsDoNotAutoTrustUnknownSender`, `PropertyAndPerformanceRegressionTest#shieldOffAndWhitelistedSenderInvariants_holdAcrossRandomizedTraffic` | `E3` (JVM), `E3*` (Robolectric) |
| Fraud alert preservation | Pure-JVM, Robolectric | `CriticalMessageDetectorTest`, `ShieldEngineCharacterizationTest#primaryOtpLateOverride_upgradesToKnownServiceWithDomain` | `E3` (JVM), `E3*` (Robolectric) |
| Call screening | Pure-JVM | `CallScreeningPolicyTest` | `E3` (JVM), `E4/E5` pending |
| Notification correlation | Pure-JVM, Robolectric | `CompanionProtectionPolicyTest`, `SmsReceiverAndLifecycleTest#notificationListener_preservesLegitimateAndCancelsOnlyCorrelatedSuppressed` | `E3` (JVM), `E3*` (Robolectric) |
| Companion protection | Pure-JVM | `CompanionProtectionPolicyTest#singleSenderRedactedChat_neverTriggersSuppression`, `multiSenderRedactedBurst_triggersCompanionSuppression` | `E3` (JVM) |
| Process death & persistent state restoration | Pure-JVM, Robolectric | `PersistentStateRecoveryTest`, `ProductionIntegrationTest#receiverEnginePersistsAndReloadsCalmBaseline`, `SmsReceiverAndLifecycleTest#deliveryJournal_reconcilesInterruptedPendingDeliveriesIdempotently` | `E3` (JVM), `E3*` (Robolectric) |
| Database migrations | Robolectric, Instrumentation | `AttackLogStoreAndDatabaseTest`, `QuarantineStorageTest`, `QuarantineKeystoreDeviceTest#roomUpgradeEncryptsLegacyBodiesUsingPlatformKeystore` | `E3*` (Robolectric), `E5` (Device) |
| Encryption & decryption | Robolectric, Instrumentation | `QuarantineStorageTest`, `QuarantineKeystoreDeviceTest#platformKeystoreEncryptsAndAuthenticatesRecordContext` | `E3*` (Robolectric), `E5` (Device) |
| Retention cleanup | Robolectric | `ProductionIntegrationTest#applicationSchedulesRetentionAndExpiryPreservesPendingDelivery`, `AttackLogStoreAndDatabaseTest` | `E3*` (Robolectric) |
| Incident tracking | Pure-JVM, Robolectric | `CampaignForensicsTest`, `ProductionIntegrationTest#evaluatedCampaignPersistsClosesAndRecursFromRoom` | `E3` (JVM), `E3*` (Robolectric) |
| Export safety & redaction | Pure-JVM, Property, Robolectric | `SecurityHardeningTest#redactor_neverLeavesRawOtpsOrFormulaPrefixesExposed`, `PropertyAndPerformanceRegressionTest#redactor_neverLeaksOtpsOrUnescapedCsvFormulasAcrossRandomizedSamples`, `QuarantineStorageTest` | `E3` (JVM), `E3*` (Robolectric) |
| Local-data erasure | Robolectric, Instrumentation | `QuarantineStorageTest`, `QuarantineKeystoreDeviceTest#isolatedAppEraseDeletesDatabaseAndRetiresItsKey` | `E3*` (Robolectric), `E5` (Device) |
| Permission & role changes / Reporting safety | Robolectric, CI | `ProductionIntegrationTest#reportingIntentsRequireTheUserToComposeOrDial`, `tools/apk_verification/verify_permissions.sh`, `.github/workflows/security-checks.yml` | `E3*` (Robolectric), `E4/E5` pending |
| Multipart & dual-SIM handling | Robolectric | `SmsReceiverAndLifecycleTest#smsDeliveryCoordinator_persistsAllowedSmsAndPreventsExactDuplicatesOnly`, `queueOverflow_deliversFailOpenOffMainThreadAndFinishesPendingResult` | `E3*` (Robolectric) |
| UI workflows & OEM runtime behavior | Instrumentation / Manual | *Runtime-dependent; scheduled for Phases 26–30* | `E1` (E4/E5 pending) |
