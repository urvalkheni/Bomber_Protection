# Hunt: Reverse-Engineering Competitive SMS-Bombing Defenses

This folder contains reverse-engineered intelligence, shipped-APK verification data (via REA `inspect_apk_signature`), architectural comparisons, and a concrete upgrade blueprint gathered from **7 open-source Android SMS-bombing / spam defense repositories** alongside `Bomber_Protection`.

## 1. Files in `Hunt/`

| File | Purpose |
| :--- | :--- |
| [README.md](README.md) | Executive summary, architecture & REA APK matrix, and key strategic takeaways |
| [competitor_matrix.json](competitor_matrix.json) | Machine-readable comparison of all 8 apps (permissions, interception model, detection logic, APK hashes/signing) |
| [github_landscape_metadata.json](github_landscape_metadata.json) | Raw GitHub API metadata (stars, forks, licenses, release tags, APK asset URLs) |
| [repo_deep_dives.md](repo_deep_dives.md) | Code-level technical breakdown of all 7 competitor repositories |
| [upgrade_blueprint_for_bomber_protection.md](upgrade_blueprint_for_bomber_protection.md) | Prioritized engineering roadmap to make `Bomber_Protection` best-in-class |
| [extracted_patterns_and_rules.txt](extracted_patterns_and_rules.txt) | Extracted regexes, DLT normalization rules, thresholds, and CI permission gates |

---

## 2. Architecture & Interception Matrix

| Project | Stars | Interception Model | Needs Default SMS App? | Internet Permission? | Primary Detection Mechanism |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **`Bomber_Protection`** | 6 | `SMS_DELIVER` (`abortBroadcast`) + `NotificationListenerService` | **Yes** | No | Multi-signal risk/trust scoring, DLT cluster + digit-stripped template hash, Shannon entropy, `NORMAL→SUSPICIOUS→ATTACK→LOCKDOWN`, Expect-OTP window |
| **`SpamBlocker`** | 2068 | `SMS_RECEIVED` + `CallScreeningService` + `NotificationListenerService` (Push Alert) + `PublicSMSScreeningService` | No | Yes (optional no-internet APK) | User regex match + `30s` rolling cooldown + **Lockscreen protection** (blocks 1st match if screen locked) |
| **`SpamBlocker-Extended`** | 59 | Same as `SpamBlocker` + **App & Voicemail Notification Screening** | No | Optional (`-no-internet` APK) | `SpamBlocker` rules + notification title/body candidate extraction + custom allowed alert (ring/torch/vibrate) |
| **`RemoveSpammers`** | 0 | Same as `SpamBlocker` + Glance widgets | No | **Stripped (`tools:node="remove"` + CI gate)** | `SpamBlocker` rules, Material 3 UI, verified zero-network release pipeline |
| **`anti-sms-bomb`** | 0 | `SMS_RECEIVED` + `NotificationListenerService` (`play` flavor strips `RECEIVE_SMS`) | No | **No** | NFKC + non-ASCII digit folding, multi-lang `OtpClassifier`, DLT `XX-NAME-S` normalization, `BurstEngine` (3 sensitivities + 24h auto-escalation + Android 15+ redacted fallback) |
| **`SMS-Bomb-Shield`** | 0 | `SMS_RECEIVED` + `NotificationListenerService` + `CallScreeningService` / `endCall()` | No | **No** | Trailing `>=10` events / 5 min → 30 min Bomb Mode, 42 Indian bank stems/IDs allowlist, **Fraud-Smokescreen alert**, CSV injection-safe export, 1909/1930 shortcuts |
| **`AntiBomber`** | 1 | Full **Fossify Messages 1.10.2** fork (`SMS_DELIVER` + `WAP_PUSH_DELIVER`) | **Yes** (Full SMS/MMS client) | Yes (updater) | Allowlist / contacts / blocklist policy (`libphonenumber`), `ShieldTileService` Quick Settings toggle, quarantine + inbox restore |
| **`OpenShield`** | 0 | Passive `SMS_RECEIVED` observer only | No | Yes (community reporting) | Weighted Turkish/English keyword + URL + IBAN + combo regex scoring (`>=0.60` SPAM) |

---

## 3. Shipped APK Verification (REA `inspect_apk_signature`)

| APK | Bytes | SHA-256 | Signing Schemes | `self_consistent` |
| :--- | :---: | :--- | :--- | :---: |
| `SpamBlocker.apk` (v5.21) | 8,478,093 | `e76326363d3c6383777fc037a8d442d52d242ab15586f44302d387100be09129` | v3 | `true` |
| `anti-sms-bomb.apk` (v1.0.0) | 452,124 | `88ca332b8d133f79c93fe6908890be564cabb0d2f4e20c7a8c7b465bd54fbfbc` | v2 | `true` |
| `SMS-Bomb-Shield.apk` (v0.1.5) | 16,998,191 | `39cc310c1b703b806c2167a93c6f864e464d169d7e87906f9ede86d98a36955c` | v2 | `true` |
| `RemoveSpammers.apk` (v0.1.0) | 9,858,145 | `458d1e1a160dcd6be99f9878ba791609d1a0b34724ec6d0625693f9981cd77e8` | v2, v3 | `true` |
| `SpamBlocker-Extended.apk` (v6.2.4) | 8,657,822 | `163d37d94eecba0cf0f4bed8a0d34c6a99294dfee2b411d4d2c59892c7e06d17` | v3 | `true` |
| `OpenShield.apk` (v1.4.3) | 12,166,326 | `4ae6a517014e60a44e2cd4ff8602599f9d5435f2c4908550aa15c4b21e862e69` | v1, v2 | `true` |

*(Note: `AntiBomber` has no published GitHub release APK yet. REA `inspect_apk_signature` verifies content-digest self-consistency and declared signers without executing code.)*

---

## 4. Key Strategic Verdict

`Bomber_Protection` already has the **most sophisticated anti-rotation detection engine** in this entire landscape (template hashing + sender entropy + cluster reputation + primary OTP selection + Expect-OTP intent window).

However, competitors solved **5 critical real-world problems** that `Bomber_Protection` currently misses:
1. **Fraud-Smokescreen Detection (`SMS-Bomb-Shield`)**: Attackers frequently use SMS bombing to bury a real bank debit, UPI collect, or SIM-swap alert. `Bomber_Protection` should fire a high-priority **Fraud Alert** if a sensitive financial/SIM-swap SMS arrives during `ATTACK` or `LOCKDOWN`.
2. **Call-Bombing Defense (`SMS-Bomb-Shield`, `SpamBlocker`)**: Real bombers pair SMS floods with missed-call floods. Adding `CallScreeningService` during `ATTACK`/`LOCKDOWN` closes the other half of the attack vector.
3. **Daily-Driver Default SMS App Friction (`AntiBomber`, `anti-sms-bomb`)**: `Bomber_Protection` takes `ROLE_SMS` without implementing `Telephony.Sms.Inbox` insertion for `ALLOW`ed messages or a full SMS UI, and its `OemSmsNotificationListenerService` currently cancels *all* SMS notifications when Shield is ON. Either complete the inbox-insertion + scoped notification suppression (or fork Fossify Messages like `AntiBomber`), or offer a non-default-SMS `NotificationListenerService` mode like `anti-sms-bomb`.
4. **Android 15+ Notification Redaction & 6s Clear Delay (`anti-sms-bomb`)**: Android 15 redacts OTP notification bodies from `NotificationListenerService`, and clearing notifications in `< 5s` triggers OS listener throttling (`RAPID_CLEAR_NOTIFICATIONS_BY_LISTENER`).
5. **Lockscreen Protection & 24h Post-Flood Sensitivity (`SpamBlocker`, `anti-sms-bomb`)**: Tightening sensitivity while the screen is locked or for 24h after a confirmed flood stops repeat waves immediately.
