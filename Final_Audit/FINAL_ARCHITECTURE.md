# Final Architecture

1. **`shield-core` (Pure Java 17, 0 Android dependencies):**
   - `config/`: `DetectionConfig` (`v4-adaptive-1`, plus `staticBaseline()`)
   - `model/`: `SmsEvent`, `ShieldDecision` (with `criticalAlert`), `DetectionContext`, `DetectionEvidence`
   - `ports/`: `TrustContextPort`, `ReputationRepository`, `CampaignRepository`, `StateRepository`, `TimeProvider`
   - `normalization/`: `MessageNormalizer` (1024-char bound, NFKC, zero-width strip, digit folding), `SenderNormalizer` (DLT `-[STPG]` strip, collision-safe), `TemplateHasher` (SHA-256 + Jaccard)
   - `state/`: `SlidingWindow`, `EngineStateSnapshot`
   - `detection/`: `BurstDetector`, `EntropyAnalyzer`, `SenderAnalyzer`, `TemplateAnalyzer`, `CampaignDetector`, `CriticalMessageDetector`, `AnomalyDetector`
   - `otp/`: `OtpClassifier`, `OtpGroupManager`, `PrimaryOtpSelector`
   - `scoring/`: `RiskScorer`, `TrustScorer`, `ConfidenceScorer`
   - `policy/`: `EscalationPolicy` (`RECOVERY` hysteresis), `DecisionPolicy`, `TrustPolicy`, `CompanionProtectionPolicy`
   - `calls/`: `CallEvent`, `CallDecision`, `CallScreeningPolicy`
   - `forensics/`: `SensitiveDataRedactor`, `CampaignIncidentTracker`
   - `engine/`: `CoreShieldEngine`
   - `bench/`: `BenchmarkReplayCli`

2. **`app` (Android Platform, Room v6, XML UI):**
   - Delivery & Lifecycle: `SmsReceiver` (`goAsync()` + 200-item fail-open queue), `SmsDeliveryCoordinator` (delivery journal + reconciliation), `SmsInboxWriter` (dedup), `SmsSender`, `ComposeSmsActivity`, `HeadlessSmsSendService`, `ShieldTileService`
   - Call & Notification Defense: `ShieldCallScreeningService` (1.5s fail-open deadline), `OemSmsNotificationListenerService` (scoped + Companion redacted fallback), `IncomingSmsNotifier`, `FraudAlertNotifier`, `OtpFilterNotifier`
   - Data & Security: `ShieldDatabase` (v6, no `allowMainThreadQueries()`), `QuarantineCrypto`, `PrivacyPolicyManager`, `ShieldLogger`, `DeviceCapabilityDiagnostics`, `ReportingHelper`
   - UI: `MainActivity`, `InboxActivity`, `ConversationActivity`, `AttackLogActivity`, `WhitelistActivity`, `SettingsActivity`
