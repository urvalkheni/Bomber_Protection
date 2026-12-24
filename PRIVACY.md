# Privacy Policy (`Bomber_Protection` / SMS Shield)

**Effective Date:** 2026-12-24

## 1. Zero Data Collection / Zero Network Access
`Bomber_Protection` is an **offline-first** Android application. It declares **no `INTERNET` permission** and cannot transmit your SMS messages, contacts, call metadata, logs, or device identifiers over any network.

## 2. Data Stored Locally on Device
- **SMS Decision & Quarantine Logs (`shield.db`):** Stores sender ID, message body (for quarantine review and restoration), decision, reason, cluster, template hash, and campaign ID.
- **Engine State, Incidents, Baselines & Call Metadata (`shield.db`):** Stores bounded window metadata (no SMS bodies in `recent_events`), campaign incident summaries, per-SIM rate baselines, and masked call-screening events (`***1234`).
- **Settings (`shield_settings`):** Whitelist entries, learned trusted senders, policy toggles, and temporary `Expect OTP` windows.

## 3. Retention, Backup Exclusion & Export Safety
- Forensic retention defaults to **30 days** (`SettingsStore.getRetentionDays`).
- `android:allowBackup="false"` and explicit `backup_rules.xml` / `data_extraction_rules.xml` exclude `shield.db` and `shield_settings.xml` from Android cloud backups and device transfers.
- Forensic exports are stored in app-private internal storage (`filesDir/exports/`) and shared only via scoped `FileProvider`, with OTPs redacted (`[OTP_REDACTED]`) and phone numbers masked (`+******3210`) by default.

## 4. User Control & Right to Erasure (DPDP Act 2023)
- Users can invoke full local data erasure via `PrivacyPolicyManager.wipeAllUserData(context)` (clears all Room tables, `SharedPreferences`, and internal exports) or by uninstalling the app.
