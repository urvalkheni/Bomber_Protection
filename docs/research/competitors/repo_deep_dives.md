# Competitor Repository Deep Dives

Code-level reverse-engineering notes from cloning and inspecting all 7 competitor repositories alongside REA APK signature verification.

---

## 1. `aj3423/SpamBlocker` (2,068 ⭐, MIT, Kotlin)
- **Interception Model:** Does **not** request Default SMS App (`ROLE_SMS`). Uses `SmsReceiver` (`SMS_RECEIVED`), `WapPushReceiver` (`WAP_PUSH_RECEIVED`), `CallScreeningService`, and `PublicSMSScreeningService` (Binder/Messenger IPC so external SMS apps can ask SpamBlocker whether to block).
- **SMS Bomb Engine (`spam/blocker/service/checker/Checker.kt` — `Checker.SmsBomb`, `SharedPref.kt` — `spf.SmsBomb`):**
  - Priority `20` in `defaultSmsCheckers`.
  - Matches `cCtx.smsContent` against a user-configured regex (`spf.regexStr`, defaults to `""`).
  - **Lockscreen Protection:** If `spf.isLockScreenProtectionEnabled` (default `true`) and `Util.isDeviceLocked(ctx)` is true, it blocks even the **first** matching OTP/bomb message.
  - **Rolling Cooldown:** Uses `sms_bomb_interval` (default `30s`). If `lastBombTime + interval * 1000 > now`, blocks; unconditionally updates `spf.timestamp = Now.currentMillis()` on every match so a continuous flood extends the block window.
- **Notification Handling:** Upstream `NotificationListenerService` only implements **Push Alert** (temporarily allowlisting calls/SMS for `duration` minutes after a watched app posts a matching notification).

---

## 2. `KerballOne/SpamBlocker-Extended` (59 ⭐, MIT, Kotlin)
- **What It Adds Over `SpamBlocker`:**
  - **App & Voicemail Notification Screening (`NotificationListenerService.kt`):** Watches user-selected packages, skips `FLAG_GROUP_SUMMARY`, deduplicates via `"$pkgName|$title|$text"`, extracts phone-number candidates from `EXTRA_TITLE` / `EXTRA_TEXT` (`phoneNumberCandidateRegex`), runs `Checker.defaultSmsCheckers` or `Checker.basicNotificationCheckers`, and calls `cancelNotification(sbn.key)` if blocked.
  - **Custom Allowed Notification Alert (`AllowedNotificationAlert.kt`):** Because users mute the target app's channel to avoid spam flashes before dismissal, SpamBlocker-Extended fires its own ringtone (3s), vibration (400ms), camera torch flash (3x 300ms), and `FULL_WAKE_LOCK | ACQUIRE_CAUSES_WAKEUP` (3s) when a screened notification is allowed.

---

## 3. `hdg-agent/RemoveSpammers` (0 ⭐, MIT, Kotlin)
- **What It Adds Over `SpamBlocker`:**
  - **Strict Offline Guarantee:** `AndroidManifest.xml` explicitly strips `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_NETWORK_STATE`, `CHANGE_WIFI_STATE`, and `NEARBY_WIFI_DEVICES` using `tools:node="remove"`.
  - **CI Enforcement (`scripts/verify_release_artifacts.sh`):** Runs `aapt2 dump permissions` and inspects built APK/AAB manifests in GitHub Actions to fail the build if any network/Wi-Fi permission leaks in transitively, and enforces `targetSdk >= 36`, `YYYYMMDD` `versionCode`, and non-debuggable release signing.
  - **UI:** Replaces ViewBinding with Material 3 + Glance app widgets (`ProtectionToggleWidgetReceiver`, `StatsSummaryWidgetReceiver`, `RecentBlockedWidgetReceiver`).

---

## 4. `Maadhav/anti-sms-bomb` (0 ⭐, GPL-3.0, Pure Java 17)
- **Footprint:** Zero third-party libraries (`app/build.gradle` has only `junit:4.13.2` for tests). Ships at **452,124 bytes (~441 KB)** using pure `android.*` / `java.*`, custom `Canvas` views, and raw `SQLiteOpenHelper`.
- **Flavors:** `full` uses `RECEIVE_SMS` + `NotificationListenerService` (`GuardService`); `play` flavor strips `RECEIVE_SMS` and `SmsReceiver` (`tools:node="remove"`) to survive Play Store SMS policy review.
- **OTP Classifier (`dev.quietguard.core.OtpClassifier`):**
  - NFKC normalization, strips zero-width/direction marks, folds non-ASCII digits to ASCII `0-9` (up to `MAX_CHARS = 700`).
  - Filters out amounts/account refs (`REFERENCE_BEFORE`), units (`UNIT_AFTER`), years near months, masked numbers (`xx1234`, `6019****`), and URL params.
  - Supports multi-language `STRONG` phrases, `<#>` SMS Retriever prefix, `WEB_OTP` (`@domain #code`), and `DO_NOT_SHARE` warnings.
- **DLT Sender Normalization (`dev.quietguard.core.Sender`):** Strips Indian 2-letter header and `-[STPG]` suffix (`VM-AMAZON`, `JD-SWIGGY-S` → `AMAZON`, `SWIGGY`), normalizes phone numbers to last 10 digits.
- **Burst Engine (`dev.quietguard.core.BurstEngine`):**
  - 3 sensitivity levels (`EARLY`: 3 msgs / 3 senders / 5 min; `BALANCED`: 5 / 4 / 2 min; `HEAVY`: 8 / 6 / 1 min), 5-minute quiet period to end flood.
  - **24-Hour Post-Flood Alert (`Settings.onAlert`):** Automatically drops sensitivity to `EARLY` for 24 hours after a sizeable flood ends.
  - **Android 15+ Redacted Notifications (`Alert.read`, `Settings.blindRule`):** Detects OS-redacted OTP notifications (`android:string/redacted_notification_message`) and applies stricter `blindRule` thresholds (`5/4/5m`, `8/6/2m`, `12/8/1m`) with `anyCount = 100_000` so normal chats never trigger.
  - **OS Throttling Avoidance:** Holds a partial wake lock (`MUTE_TAIL_MS = 45s`) to suppress notification effects and waits `CLEAR_DELAY_MS = 6000 ms` before `cancelNotification` to avoid Android's `< 5s` `RAPID_CLEAR_NOTIFICATIONS_BY_LISTENER` penalty.
  - **Practice Flood Test (`Practice.java`):** Generates 10 synthetic OTP notifications (1/sec) through a separate `practiceEngine` so users can verify setup safely.

---

## 5. `vishpillai/SMS-Bomb-Shield` (0 ⭐, Apache-2.0, Kotlin)
- **Interception & Call Bombing:** Uses `SMS_RECEIVED` + `NotificationListenerService` (`SmsNotificationSilencer`) + **`CallScreeningService` (`BombCallScreeningService`)** + **`CallStateReceiver` (`TelecomManager.endCall()` fallback when Truecaller holds `ROLE_CALL_SCREENING`)**.
- **Flood Engine (`FloodDetector.kt`, `ShieldEngine.kt`):** Triggers 30-minute Bomb Mode when `>= 10` non-allowlisted SMS + calls arrive in 5 minutes.
- **Bank Allowlist (`KnownBanks.kt`):** Parses Indian DLT headers (`^(?:[A-Z]{2}-)?([A-Z0-9]{3,11})(?:-[A-Z])?$`) against 22 bank stems + 20 exact IDs so real bank OTPs are never counted or silenced.
- **Fraud-Smokescreen Detection (`SensitiveSmsClassifier.kt` + `Notifier.fraudAlert`):** Flags SMS matching `bankNames`, `strongTerms` (`net banking`, `mpin`, `cvv`, `sim swap`, `upi pin`, `collect request`), or `moneyMoved` (`debited|credited|withdrawn|transferred`) + `accountRef`. If one arrives during Bomb Mode, fires a high-priority **Fraud Alert** warning of potential account takeover.
- **Evidence Export & Reporting:**
  - `EvidenceExporter.kt` neutralizes CSV formula injection (prefixing `=@\t\r` and non-phone `+-` with `'`) and omits message bodies.
  - `ReportTab` provides 1-tap `smsto:1909` (pre-filled with top attacker), `tel:1930`, `sancharsaathi.gov.in` (Chakshu), and `cybercrime.gov.in`.

---

## 6. `KrametDD/antibomber` (1 ⭐, GPL-3.0, Kotlin)
- **Architecture:** Forks **Fossify Messages 1.10.2** (`org.fossify.messages.*`) so that taking `ROLE_SMS` gives the user a complete, production-ready SMS/MMS client (threads, MMS, scheduled messages, archive, recycle bin).
- **Policy (`SmsDeliveryPolicy.kt`):** Simple allowlist / contacts / blocklist policy using `libphonenumber` (`PhoneNumberUtil`) for E.164 normalization and masked log display (`+7 ••• •• XX`), plus `AndroidSmsInboxRestorer` to restore quarantined items into the system SMS inbox.
- **UX & Testing:** Includes a **Quick Settings Tile (`ShieldTileService`)** for 1-tap shield toggling and **24 Robolectric/JUnit tests** covering `SmsReceiver`, `MmsReceiver`, `AntiBomberDatabase`, and `AndroidSmsInboxRestorer`.

---

## 7. `rasne-dev/OpenShield` (0 ⭐, GPL-3.0, Kotlin)
- **Architecture:** Passive `SMS_RECEIVED` observer using `goAsync()` in `SmsReceiver`; cannot abort delivery or cancel notifications on modern Android.
- **Detection (`RuleEngine.kt`, `SpamDetectionEngine.kt`):** Weighted Turkish/English keyword, suspicious URL, IBAN, gambling brand, and combo regex rules (`>= 0.60` SPAM, `>= 0.45` SUSPICIOUS) with early-exit OTP/invoice/cargo whitelists and `TFLiteClassifier` stub.
- **Security Note:** Repository root contains `openshield-release.jks` (do not replicate).
