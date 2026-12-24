# 08 — Target Architecture

Target V3–V5 modular architecture separating platform-independent detection from Android lifecycle adapters:

1. **`shield-core` (Pure Java 17, zero Android dependencies):**
   - `normalization/`: `MessageNormalizer` (NFKC, zero-width strip, digit folding), `SenderNormalizer` (DLT prefix/suffix strip), `TemplateHasher`.
   - `detection/`: Independent analyzers (`BurstDetector`, `EntropyAnalyzer`, `TemplateAnalyzer`, `CampaignDetector`, `CriticalMessageDetector`) wrapped with per-analyzer fault isolation (fail-open).
   - `otp/`: `OtpClassifier`, `OtpGroupManager`, `PrimaryOtpSelector`, `ExpectedOtpPolicy`.
   - `policy/` & `scoring/`: `DecisionPolicy`, `SafetyPolicy` (fail-open watchdog, critical alert protection), `EscalationPolicy` (hysteresis + recovery state), `RiskScorer`, `TrustScorer`, `ConfidenceScorer`.
   - `ports/`: `StateRepository`, `ReputationRepository`, `TimeProvider` (`elapsedRealtime` for windows, wall clock for forensics).

2. **`app/` (Android Platform & UI Layer):**
   - `platform/sms/`: `SmsReceiver` (`goAsync()` + bounded fail-open executor), `SmsInboxWriter` (persists `ALLOW`ed SMS), `SmsDeliveryCoordinator` (duplicate guard).
   - `platform/calls/`: `ShieldCallScreeningService` (active during `ATTACK`/`LOCKDOWN`).
   - `platform/notification/`: Scoped `OemSmsNotificationListenerService` + `FraudAlertNotifier`.
   - `data/`: Async Room DAOs, `engine_state` + `recent_events` + `delivery_records` tables, `BackupRules` excluding DB/prefs, formula-safe CSV/JSON export.
