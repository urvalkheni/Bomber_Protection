# SMS Shield (`Bomber_Protection`) — Current System Report

**Package:** `com.smsshield.bomberprotection` (`versionName "3.0.0"`, `versionCode 3`, `minSdk 26`, `targetSdk 34`, Java 17)
**Privacy Guarantee:** Zero `android.permission.INTERNET` / network permissions; 100% on-device processing.

---

## 1. Architecture & Modules

```text
Incoming SMS (SMS_DELIVER) ──► SmsReceiver (goAsync + bounded executor + IO overflow fallback)
                                 │
                                 ▼
                       SmsDeliveryCoordinator (PENDING journal + fail-open recovery)
                                 │
                                 ▼
                       ShieldEngine ──► shield-core (CoreShieldEngine: Pure Java 17)
                          │                ├─ MessageNormalizer / SenderNormalizer / TemplateHasher
                          │                ├─ BurstDetector (LRU-bounded) / TemplateAnalyzer / EntropyAnalyzer
                          │                ├─ CriticalMessageDetector / OtpGroupManager / TrustPolicy
                          │                └─ DecisionPolicy / EscalationPolicy
                          ├──► ALLOW ──► SmsInboxWriter (SIM+timestamp dedup) ──► Telephony.Sms.Inbox
                          └──► QUARANTINED / SILENCED ──► QuarantineCrypto (AES-256-GCM Keystore)
                                                            └──► Room DB v8 (ShieldDatabase)
```

- **`shield-core/` (Pure Java 17):** Zero Android framework dependencies; implements detection, normalization, trust/anti-poisoning, call-screening policy, companion notification policy, redaction, and offline replay CLI (`BenchmarkReplayCli`).
- **`app/` (Android SDK 34):** Room v8 persistence (`ShieldDatabase`), Android Keystore encryption (`QuarantineCrypto`), `SmsReceiver`, `SmsDeliveryCoordinator`, `SmsInboxWriter`, `InboxActivity`, `ConversationActivity`, `ComposeSmsActivity`, `SmsSender`, `HeadlessSmsSendService`, `ShieldCallScreeningService`, `OemSmsNotificationListenerService`, `ShieldTileService`, `RetentionJobService`, `AttackLogActivity` (`FLAG_SECURE`), and `SettingsActivity`.

---

## 2. Operating Modes & Explicit Limitations

| Mode | Capabilities | Limitations |
| --- | --- | --- |
| **Full Protection (`ROLE_SMS`)** | Intercepts `SMS_DELIVER`, writes allowed SMS to `Telephony.Sms.Inbox` with `(sender, body, subId, timestampMs)` dedup, quarantines/restores floods, detects critical alerts, sends single/multipart SMS. | **SMS-only:** MMS downloading/filtering (`MmsReceiver` is a `ROLE_SMS` stub) and RCS chats are **unsupported** under zero-`INTERNET` constraints. Outgoing SMS uses default `SmsManager` without per-SIM selection or delivery callbacks. |
| **Companion Protection** | Preserves user's existing Default SMS app; cancels correlated or Android 15+ multi-sender redacted burst notifications via `OemSmsNotificationListenerService`. | Cannot intercept `SMS_DELIVER` or quarantine raw SMS bodies. |
| **Call Screening (`ROLE_CALL_SCREENING`)** | Silences or rejects unknown calls during active SMS floods or emergency call lockdown (`ShieldCallScreeningService`). | Requires Android 10+ (API 29+) and user-granted `ROLE_CALL_SCREENING`. |

---

## 3. Security, Quarantine & Data Handling

- **Quarantine Encryption (`QuarantineCrypto`):** Filtered log bodies and `PENDING` delivery journal bodies are encrypted with Android Keystore AES-256-GCM (provider-generated IV) and AAD context binding `(recordType, sender, timestamp)`. Completed journal rows clear plaintext/ciphertext bodies.
- **Metadata-Only Forensic Exports:** CSV and JSON exports written to `filesDir/exports/` (shared via `FileProvider`, `exported="false"`) redact OTPs, mask phone numbers, neutralize CSV formula prefixes (`=`, `+`, `-`, `@`, `\t`, `\r`), and **omit raw message bodies**.
- **Backup & Erasure:** `android:allowBackup="false"` with explicit `data_extraction_rules.xml` and `backup_rules.xml` exclusions for `shield.db*`, preferences, and `exports/`. `PrivacyPolicyManager.wipeAllUserData` cancels retention jobs, deletes the Room database and sidecars, and retires the Keystore key.
- **Machine Learning:** No production ML classifier is active; detection is deterministic heuristic + adaptive baseline (`shield-core`).

---

## 4. Verified Metrics & Evidence Levels

- **Pure-JVM Unit, Property & Performance Tests (`E3`):** `:shield-core:test :shield-core:jacocoTestReport` **PASSED** (85.7% line coverage, 70.2% branch coverage).
- **Synthetic Benchmark & Ablation (`E3`, offline replay only):**
  - Tuning split (145 events, 4 campaigns): `TP=77, FP=0, TN=54, FN=14` (all 14 FNs are intentional `otp_primary_selected` warm-up; 0 missed established-campaign events), Precision `1.0000`, Recall `0.8462`, F1 `0.9167`, Critical `2/2`.
  - Held-out split (45 events, 2 campaigns): `TP=20, FP=0, TN=18, FN=7` (all 7 warm-up `otp_primary_selected`), Precision `1.0000`, Recall `0.7407`, F1 `0.8511`, Critical `2/2`.
  - *Caveat:* Synthetic replay metrics do not constitute real-world carrier precision/recall claims.
- **Physical Device (`E5` partial — Xiaomi `23122PCD1I` / `garnetp_in`, HyperOS `V816`, Android 16 API 36):**
  - Phase 23 `QuarantineKeystoreDeviceTest` (3 instrumentation tests: Keystore AES-GCM, Room 7→8 migration, local erase) passed under disposable package ID.
  - Installed `v3.0.0` (`versionCode=3`) verified zero `INTERNET` permission, clean `MainActivity` launch (`WaitTime=1151ms`), `RequestRoleActivity` onboarding, and 0 `AndroidRuntime:E` crashes.
- **Blocked / Unverified (`E2`/`E3*`/`E4` pending):** Local `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and Android Emulator (`E4`) are blocked on this host due to missing Android SDK `platforms/android-34` and `emulator` packages. Full interactive SMS-role, call-screening, OEM notification, reboot, and multi-OEM (`Pixel`, `Samsung`, `Oppo`, `Vivo`) tests remain unverified.
