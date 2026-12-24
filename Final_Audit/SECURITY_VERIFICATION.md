# Security Verification Report

- **Zero `INTERNET` / Network Permissions:** Verified via `AndroidManifest.xml` inspection and CI `tools/apk_verification/verify_permissions.sh` (`aapt2 dump permissions`).
- **Backup & Data Extraction:** `android:allowBackup="false"` with `backup_rules.xml` and `data_extraction_rules.xml` excluding `shield.db` and `shield_settings.xml`.
- **Internal Exports & `FileProvider`:** Exports written to `filesDir/exports/` and shared via non-exported `FileProvider` (`FLAG_GRANT_READ_URI_PERMISSION`).
- **Export Safety:** `SensitiveDataRedactor` neutralizes CSV formulas (`=`, `+`, `-`, `@`, `\t`, `\r` while preserving `+91...`), redacts OTPs (`[OTP_REDACTED]`), masks phone numbers (`+******3210`), and includes `records_sha256`.
- **Lockscreen & Logging Privacy:** `VISIBILITY_PRIVATE` on all notification channels; `ShieldLogger` masks OTPs.
- **No Committed Secrets:** Verified zero `.jks`, `.keystore`, or `.env` files in repository.
- **License Compliance:** Zero GPL-3.0 source code copied from competitors.
