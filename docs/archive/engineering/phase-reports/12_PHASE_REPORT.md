# Phase 12 Report — Application Security & Privacy Hardening

- **Phase:** `12 — Application Security & Privacy Hardening`
- **Branch:** `security/privacy-hardening`
- **Starting Commit:** `a3c176f` (`feat/campaign-intelligence`)

## 1. Confirmed Issues Addressed
- `F-013`: `allowBackup` was `true` and `backup_rules.xml` was unlinked and stale.
- `F-015` (storage path): Forensic exports wrote to external storage (`getExternalFilesDir`) without scoped `FileProvider`.
- Notifications lacked `VISIBILITY_PRIVATE` lockscreen privacy.

## 2. Changes Implemented
- **Manifest, Backup & FileProvider (`AndroidManifest.xml`, `res/xml/`):**
  - Set `android:allowBackup="false"`, linked `backup_rules.xml` and `data_extraction_rules.xml` excluding `shield.db` and `shield_settings.xml`.
  - Added `FileProvider` (`${applicationId}.fileprovider`, `exported="false"`) with `res/xml/file_paths.xml` (`files-path` `exports/`).
  - Moved `AttackLogStore.exportDir()` to internal `getFilesDir()/exports` and added `createExportShareIntent()`.
- **At-Rest Protection, Erasure & Logging:**
  - Added `QuarantineCrypto.java` (standard `AndroidKeyStore` AES-256-GCM helper).
  - Added `PrivacyPolicyManager.java` (`wipeAllUserData()` for DPDP Act 2023 erasure).
  - Added `ShieldLogger.java` (OTP-redacting logger wrapper).
  - Added `NotificationCompat.VISIBILITY_PRIVATE` to `IncomingSmsNotifier`, `FraudAlertNotifier`, and `OtpFilterNotifier`.
- **Docs & Tests:** Added `docs/threat_model/THREAT_MODEL.md`, updated `PRIVACY.md`, and added `SecurityHardeningTest.java` (2 tests).

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL` — all **33** pure-JVM tests passed).
- `AndroidManifest.xml` verified to declare zero `INTERNET` / network permissions.

## 4. Commit Status
- Committed on branch `security/privacy-hardening` (not merged into `main`).
