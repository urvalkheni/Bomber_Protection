# 01 — Repository Map

## 1. Top-Level Structure

| Path | Role |
| :--- | :--- |
| `build.gradle`, `settings.gradle`, `gradle.properties` | Root Gradle config (AGP `8.5.0`, no Gradle wrapper present) |
| `build_log.txt` | Prior Windows build attempt log (`gradlew.bat` missing) |
| `README.md`, `CURRENT_SYSTEM_REPORT.md` | Project documentation and v2 system report |
| `docs/` | 5 research & protocol reference markdown files |
| `Hunt/` | 6 competitive intelligence files (7 competitor repos + 6 REA-verified APKs) |
| `Upgradation_Plan/` | Master roadmap (`plans.md`, `things.md`, `phases/00_PHASE.md`..`19_PHASE.md`) |
| `app/` | Single Android application module |

## 2. Application Source Map (`app/src/main/java/com/smsshield/bomberprotection/`)

| File | Subsystem | Key Classes / Methods |
| :--- | :--- | :--- |
| `SmsReceiver.java` | SMS Interception | `onReceive`, `isOtpMessage`, `deriveSimContext`, `firstValidExtra` |
| `ShieldEngine.java` | Detection & Policy | `evaluate`, `evaluateOtpDecision`, `computeRiskScore`, `computeTrustScore`, `computeOtpPriorityScore`, `deriveEscalation`, `applyAttackCooldown`, `clusterKey`, `messageHash`, `senderEntropy`, `removePriorPrimaryOtpFromInbox`, `isContact` |
| `SettingsStore.java` | Preferences & Intent | `isShieldOn`, `isContactsOnly`, `getWhitelist`/`addWhitelist`, `getLearnedTrustedSenders`, `startExpectOtpWindowForService`, `isExpectOtpWindowActive`, `incrementSenderSuccessCount` |
| `AttackLogStore.java` | Forensics & Restore | `addLog`, `getLogs`, `getQuarantineOtpGroups`, `getStats`, `exportJson`, `exportCsv`, `restoreQuarantined` |
| `ShieldDatabase.java` | Room DB (`shield.db` v2) | `MIGRATION_1_2`, `get`, `attackLogDao`, `senderClusterReputationDao`, `campaignFingerprintDao` |
| `AttackLogEntity.java` / `AttackLogDao.java` | Room Table | `attack_logs` |
| `SenderClusterReputationEntity.java` / `Dao` | Room Table | `sender_cluster_reputation` |
| `CampaignFingerprintEntity.java` / `Dao` | Room Table | `campaign_fingerprint` |
| `OemSmsNotificationListenerService.java` | OEM Hardening | `onNotificationPosted`, `looksLikeSmsSource` |
| `SmsNotificationSuppressor.java` | OEM Hardening | `suppress`, `cancelKnownSmsNotifications`, `suppressSmsChannelImportance` |
| `OtpFilterNotifier.java` | User Alerts | `notifyFilteredOtp`, `ensureChannel` |
| `MainActivity.java` | Dashboard UI | `onCreate`, `requestRuntimePermissions`, `requestDefaultSmsRole`, `refreshStats`, `showExpectOtpDialog` |
| `AttackLogActivity.java` | Logs & Restore UI | `onCreate` (CSV/JSON export, group rows, long-press restore/trust) |
| `WhitelistActivity.java` | Whitelist UI | `onCreate`, `reload` |
| `MmsReceiver.java` | Role Stub | Empty `onReceive` |
| `ComposeSmsActivity.java` | Role Stub | Calls `finish()` immediately |
| `HeadlessSmsSendService.java` | Role Stub | Returns `null` from `onBind` |

## 3. Manifest & Resources

- `app/src/main/AndroidManifest.xml`: Declares `RECEIVE_SMS`, `READ_SMS`, `SEND_SMS`, `WRITE_SMS`, `READ_CONTACTS`, `POST_NOTIFICATIONS` (zero `INTERNET`). Sets `android:allowBackup="true"` without referencing `backup_rules.xml`.
- `app/src/main/res/layout/`: `activity_main.xml`, `activity_logs.xml`, `activity_whitelist.xml`
- `app/src/main/res/values/`: `strings.xml`, `themes.xml`
- `app/src/main/res/xml/backup_rules.xml`: Excludes `attack_logs.xml` (stale; Room uses `shield.db`).
