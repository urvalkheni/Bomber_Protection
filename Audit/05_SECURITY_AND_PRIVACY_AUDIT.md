# 05 — Security and Privacy Audit

## 1. Permissions & Network Posture
- **Positive:** `AndroidManifest.xml` does **not** declare `INTERNET` or `ACCESS_NETWORK_STATE`. The app is offline-capable by design.
- **Gap:** No automated CI check (`aapt2 dump permissions`) prevents transitive libraries from injecting `INTERNET`.

## 2. Backup & Data-at-Rest Exposure
- **Confirmed Issue (`F-013`):** `AndroidManifest.xml` sets `android:allowBackup="true"` without `android:fullBackupContent="@xml/backup_rules"` or `android:dataExtractionRules`. Meanwhile, `res/xml/backup_rules.xml` only excludes `attack_logs.xml` (stale), leaving `shield.db` and `shield_settings.xml` eligible for cloud/ADB backup.
- **Confirmed Issue (`F-015`):** `AttackLogStore.addLog` stores full `body` (including OTPs) in `attack_logs`, and `exportJson()` writes raw `body` to `getExternalFilesDir(null)/exports/`.

## 3. Export & Injection Risks
- **Confirmed Issue (`F-014`):** `AttackLogStore.csvCell()` quotes fields but does not prefix `=`, `+`, `-`, `@`, `\t`, `\r` with `'`, leaving exported CSVs vulnerable to spreadsheet formula injection.

## 4. Trust & Reputation Poisoning
- **Confirmed Issue (`F-016`):** `ShieldEngine.java:397-404` auto-promotes any unknown sender to `learned_trusted_senders` after `3` `ALLOW`ed OTPs (`AUTO_TRUST_AFTER_SUCCESS_COUNT = 3`), and clears `senderSuccessCount` only on promotion. An attacker can warm up a sender ID with 3 spaced OTPs before launching a flood or phishing payload.

## 5. Exported Components
- `SmsReceiver` (`BROADCAST_SMS`), `MmsReceiver` (`BROADCAST_WAP_PUSH`), `ComposeSmsActivity` (`SENDTO`), `HeadlessSmsSendService` (`SEND_RESPOND_VIA_MESSAGE`), and `MainActivity` (`LAUNCHER`) are appropriately permission-gated or standard role entry points. `AttackLogActivity` and `WhitelistActivity` have `exported="false"`.
