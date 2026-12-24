# Changelog

All notable changes to `Bomber_Protection` will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [3.0.0] - 2026-12-24

### Added
- **Modular Pure-Java Core (`shield-core`):** Extracted platform-independent detection, normalization, OTP selection, scoring, escalation, call-screening policy, and forensic modules (`36` JVM unit tests).
- **Reliable SMS Delivery & Lifecycle:** `SmsInboxWriter` (deduplicated `Telephony.Sms.Inbox` persistence), `IncomingSmsNotifier`, `SmsDeliveryCoordinator` (durable delivery journal + reconciliation), `AppExecutors` (`goAsync()` bounded 200-item fail-open queue), and scoped `OemSmsNotificationListenerService` (`SuppressedNotificationRegistry`).
- **Persistent State & `RECOVERY` Hysteresis:** Room v3–v6 tables (`engine_state`, `recent_events`, `delivery_records`, `call_events`, `behavioral_baselines`, `protection_incidents`) with crash/restart recovery and clock-jump protection.
- **Unicode & DLT Normalization:** NFKC, zero-width stripping, Unicode decimal digit folding, Indian DLT `-[STPG]` suffix stripping, and bounded near-template Jaccard similarity.
- **Fraud-Smokescreen Defense:** `CriticalMessageDetector` + bounded `FraudAlertNotifier` + `ReportingHelper` (`1909`, `1930`, Chakshu, Cybercrime).
- **Optional Call-Bombing Protection:** `ShieldCallScreeningService` (`ROLE_CALL_SCREENING`, 1.5s fail-open deadline) + `CallScreeningPolicy`.
- **Adaptive Behavioral Intelligence:** `AnomalyDetector` (per-SIM calm-traffic EMA + MAD with anti-poisoning) + `ConfidenceScorer` + static fallback.
- **Security & Privacy Hardening:** `allowBackup="false"`, `backup_rules.xml` & `data_extraction_rules.xml`, internal `FileProvider` exports, `QuarantineCrypto` (`AndroidKeyStore` AES-256-GCM), `PrivacyPolicyManager.wipeAllUserData()`, `SensitiveDataRedactor` (OTP masking & CSV formula-injection neutralization), and `VISIBILITY_PRIVATE` notifications.
- **Android Compatibility & Messaging UX:** `CompanionProtectionPolicy` (Android 15+ redacted burst fallback), `DeviceCapabilityDiagnostics`, `SmsSender`, functional `ComposeSmsActivity`, `HeadlessSmsSendService`, `InboxActivity`, `ConversationActivity`, `SettingsActivity`, and `ShieldTileService` Quick Settings tile.
- **Research & Benchmarks:** Python synthetic simulator, validator, and pure-JVM `BenchmarkReplayCli` (`145` events, `1.0000` precision, `0.0000` FPR, `0.57 ms` P50).

### Changed
- Removed `.allowMainThreadQueries()` from `ShieldDatabase` and moved UI/log operations off the main thread.
- Replaced destructive prior-OTP inbox deletion with non-destructive selection and reversible quarantine.
- Hardened auto-trust (`TrustPolicy`) to require `5` time-spaced (`>= 5 min`) clean OTPs with abuse revocation.

## [2.0.0-prototype] - 2026-03-06
### Added
- Initial rotating-sender heuristic engine, Room v2 logging, quarantine/restore, and `Expect OTP` window.
