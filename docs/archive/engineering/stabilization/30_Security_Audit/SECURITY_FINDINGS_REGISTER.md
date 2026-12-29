# Phase 30 — Independent Security & Privacy Findings Register (OWASP MASVS / MASTG)

## 1. MASVS Control Verification Summary

| MASVS Area | Control & Evidence | Status |
| --- | --- | --- |
| **MASVS-STORAGE** (Data at Rest & Backups) | `QuarantineCrypto` (AES-256-GCM Android Keystore, provider IV, AAD context binding), `allowBackup="false"`, `data_extraction_rules.xml` & `backup_rules.xml` excluding `shield.db*`, `shield_settings.xml`, `otp_filter_notifications.xml`, `exports/`. `PrivacyPolicyManager.wipeAllUserData` cancels retention, deletes DB/sidecars, retires Keystore key. | **PASS** (`E3*`/`E5` Phase 23) |
| **MASVS-CRYPTO** (Key Management) | Android Keystore key (`KeyGenParameterSpec`), no hardcoded keys, AAD binds record type + sender + timestamp. | **PASS** (`E5` Phase 23) |
| **MASVS-PLATFORM** (IPC, Permissions, PendingIntents) | Zero `INTERNET` / `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE`. All `PendingIntent`s in `OtpFilterNotifier`, `FraudAlertNotifier`, `IncomingSmsNotifier` use `FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`. `FileProvider` `exported="false"` scoped to `filesDir/exports/`. Exported services/receivers guarded by system permissions (`BROADCAST_SMS`, `BROADCAST_WAP_PUSH`, `BIND_SCREENING_SERVICE`, `BIND_JOB_SERVICE`, `BIND_QUICK_SETTINGS_TILE`, `SEND_RESPOND_VIA_MESSAGE`). `ComposeSmsActivity` only prefills `EditText` (no auto-send). | **PASS** (`E1`/`E2` manifest & source) |
| **MASVS-PRIVACY** (Logs, Exports, UI) | `AttackLogActivity` sets `FLAG_SECURE`. `SensitiveDataRedactor` masks 4–8 digit OTPs, masks phone numbers, and neutralizes CSV formulas (`=`, `+`, `-`, `@`, `\t`, `\r`). | **PASS** (`E3` JVM) |
| **MASVS-RESILIENCE / ENGINE** | `MessageNormalizer` (NFKC, zero-width strip, digit folding), bounded `BurstDetector` (`MAX_UNKNOWN_BUCKETS = 256`), `TrustPolicy` anti-poisoning (5 time-spaced OTPs + revocation), `SmsReceiver` off-main-thread overflow fail-open (Phase 24). | **PASS** (`E3` JVM, Phase 24–27) |

## 2. Revalidation of F-001 through F-018

All 18 prior findings (`F-001`–`F-018` in `Final_Audit/FINAL_FINDINGS_REGISTER.json`) remain **RESOLVED** in source. Phase 23 strengthened `F-013`/`F-015` (encrypted quarantine + erasure), Phase 24 strengthened `F-001`/`F-004` (off-main-thread queue overflow + SIM/timestamp dedup), and Phase 27 bounded `BurstDetector` heap growth.

## 3. Open / Residual Findings Register

| ID | Severity | Area | Finding & Impact | Status / Mitigation |
| --- | --- | --- | --- | --- |
| `SEC-30-01` | **Info** | UI Privacy | `InboxActivity` and `ConversationActivity` do not set `FLAG_SECURE` (only `AttackLogActivity` does), allowing screenshots of normal SMS threads. | Accepted by design for standard messaging UX; quarantine/forensic logs remain `FLAG_SECURE`. |
| `SEC-30-02` | **Low** | Build / Verification | `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` cannot run on this host due to missing `ANDROID_HOME` / `platforms/android-34`, leaving Phase 24+ Android code unverified locally in Robolectric/APK. | Pending CI / SDK-34 environment execution. |
