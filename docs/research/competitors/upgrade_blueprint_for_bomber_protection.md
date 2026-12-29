# Upgrade Blueprint for `Bomber_Protection`

Based on reverse-engineering all 7 competitor repositories and auditing `Bomber_Protection`'s current Java codebase, here is the prioritized roadmap to make `Bomber_Protection` the strongest, safest, and most usable SMS-bomb defense on Android.

---

## Priority 0: Fix Critical Daily-Driver Bugs

### 1. Persist `ALLOW`ed SMS to `Telephony.Sms.Inbox`
- **Problem:** In [SmsReceiver.java](../../../app/src/main/java/com/smsshield/bomberprotection/SmsReceiver.java) (historical baseline lines 37–71), when `ShieldEngine.evaluate(...)` returns `ALLOW`, `SmsReceiver` logs to `AttackLogStore` and returns without inserting the message into `Telephony.Sms.Inbox` (`content://sms/inbox`). Because `Bomber_Protection` holds `ROLE_SMS` (`SMS_DELIVER_ACTION`), Android does not automatically write it to the system SMS provider for you.
- **Fix:** For `ALLOW`ed messages, insert the message into `Telephony.Sms.Inbox` (using `ContentValues` with `address`, `body`, `date`, `read=0`, `sub_id`) and post a standard SMS notification.
- **Longer-term UX option (from `AntiBomber`):** Either build out basic conversation/reply UI or adopt a full open-source SMS client base (e.g., Fossify Messages) so users don't lose MMS/RCS/chat UX while `Bomber_Protection` holds `ROLE_SMS`.

### 2. Scope `OemSmsNotificationListenerService` to Suppressed Messages Only
- **Problem:** [OemSmsNotificationListenerService.java](../../../app/src/main/java/com/smsshield/bomberprotection/OemSmsNotificationListenerService.java) (historical baseline lines 10–24) currently cancels **every** notification from any package containing `mms`, `messag`, `telephony`, `sms`, or `hyperos` whenever Shield is ON—including `ALLOW`ed messages.
- **Fix (from `anti-sms-bomb`):**
  1. Record a short-lived `(normalizedSender, timestamp)` cache of recently suppressed/quarantined messages in `ShieldEngine` / `AttackLogStore`.
  2. Only cancel notifications whose sender/title/text matches a suppressed event (or while `LOCKDOWN` is active for non-trusted senders).
  3. Delay `cancelNotification(sbn.key)` by `6000 ms` (`CLEAR_DELAY_MS`, or handle carefully) if needed to avoid Android's `< 5s` `RAPID_CLEAR_NOTIFICATIONS_BY_LISTENER` penalty.

### 3. Move `SmsReceiver` & Room Queries Off the Main Thread
- **Problem:** [ShieldDatabase.java](../../../app/src/main/java/com/smsshield/bomberprotection/ShieldDatabase.java) (historical baseline line 47) uses `.allowMainThreadQueries()`, and `SmsReceiver.onReceive` runs Room + `ContactsContract` queries synchronously on the main thread.
- **Fix (from `OpenShield`):** Use `final PendingResult pending = goAsync();` in `SmsReceiver.onReceive` and dispatch `ShieldEngine.evaluate` + `AttackLogStore.addLog` to a single-threaded `ExecutorService` (calling `pending.finish()` in `finally`). Note: `abortBroadcast()` only works synchronously inside `onReceive` before returning—since `Bomber_Protection` holds `ROLE_SMS` (`SMS_DELIVER`), simply *not* inserting into `Telephony.Sms.Inbox` already prevents delivery!

---

## Priority 1: High-Impact Defensive Features from the Hunt

### 4. Fraud-Smokescreen Detection (from `SMS-Bomb-Shield`)
- **Why:** Attackers often trigger an SMS bomb specifically to **hide a real bank debit, UPI collect request, or SIM-swap alert** in a flood of 50+ OTPs.
- **How to add to `ShieldEngine`:**
  - Add a `SensitiveSmsDetector` check for `mpin`, `upi pin`, `cvv`, `sim swap`, `net banking`, `collect request`, or `(debited|credited|withdrawn|transferred)` + account/UPI reference (`a/c`, `xx\d{3,4}`, `upi`).
  - When `escalation == ATTACK || escalation == LOCKDOWN` (or `panicMode == true`) and a sensitive financial/SIM-swap message arrives: **never silently bury it**—force `ALLOW` (or post a dedicated high-priority **Fraud Smokescreen Alert** notification).

### 5. Call-Bombing Defense (`CallScreeningService`) (from `SMS-Bomb-Shield` & `SpamBlocker`)
- **Why:** Many SMS bomber tools simultaneously flood the victim with missed calls.
- **How to add:**
  - Register a `ShieldCallScreeningService` (`android.telecom.CallScreeningService`, `BIND_SCREENING_SERVICE`).
  - During `ATTACK` or `LOCKDOWN`, automatically reject/silence unknown callers (non-contacts, non-whitelisted) and log them into `AttackLogStore` so the user gets unified SMS + Call flood protection.

### 6. Lockscreen Tightening & 24h Post-Flood Cooldown (from `SpamBlocker` & `anti-sms-bomb`)
- **Lockscreen Mode (`SpamBlocker`):** Check `KeyguardManager.isKeyguardLocked()` inside `ShieldEngine`. When the device is locked, lower the `SUSPICIOUS` / `ATTACK` thresholds so a midnight bomber wave doesn't wake the user with 6–10 notifications before escalating.
- **24h Post-Flood Alert (`anti-sms-bomb`):** After an `ATTACK` or `LOCKDOWN` episode ends, keep `ShieldEngine` in heightened sensitivity for 24 hours so second-wave attacks escalate faster.

### 7. Harder Text & DLT Normalization (from `anti-sms-bomb`)
- **Text normalization before `messageHash` & `OTP_TOKEN_PATTERN`:**
  - Apply `Normalizer.normalize(body, Normalizer.Form.NFKC)`.
  - Strip zero-width characters (`\u200B-\u200F`, `\u202A-\u202E`, `\u2060-\u206F`, `\uFEFF`) used by spammers to evade regexes.
  - Fold non-ASCII Unicode digits (`Character.digit(ch, 10)`) to ASCII `0-9`.
- **DLT sender normalization:** Strip trailing `-[STPG]` DLT category suffixes (`VM-MARUTI-S` → `VM-MARUTI` / `MARUTI`) in `resolveServiceIdentity` so the same brand across promotional/transactional routes maps to one service identity.

### 8. Android 15+ Redacted Notification Fallback (from `anti-sms-bomb`)
- **Why:** On Android 15+, the OS redacts OTP notification content from `NotificationListenerService` (`android:string/redacted_notification_message`).
- **How to add:** If `Bomber_Protection` is ever used in a non-default-SMS companion mode (e.g., Play Store flavor), treat OS-redacted notifications as weak OTP signals against a stricter burst threshold (`5 msgs / 4 senders / 5 min`).

---

## Priority 2: UX, Trust & Verification

### 9. Quick Settings Tile & Practice Flood Test (from `AntiBomber` & `anti-sms-bomb`)
- **Quick Settings Tile (`TileService`):** Let users toggle `Shield Mode` or `LOCKDOWN` in 1 tap from the notification shade without opening the app.
- **Practice Flood Test:** Add a safe in-app simulation button that sends 10 synthetic rotating-sender OTPs through `ShieldEngine` (without touching `Telephony.Sms.Inbox`) so users can verify their setup and OEM notification behavior immediately.

### 10. Reporting Shortcuts, CSV Injection Fix & Zero-Network CI Gate (from `SMS-Bomb-Shield` & `RemoveSpammers`)
- **CSV Formula-Injection Neutralization:** In `AttackLogStore` CSV export, prefix any cell starting with `=`, `@`, `\t`, `\r`, or non-phone `+`/`-` with `'` so Excel/Sheets cannot execute formulas from attacker SMS bodies.
- **1909 / 1930 / Sanchar Saathi Shortcuts:** Add 1-tap reporting buttons in `AttackLogActivity` (e.g., `smsto:1909` pre-filled with top attacker cluster, `tel:1930`, and `sancharsaathi.gov.in`).
- **Zero-Network CI Check:** Add a GitHub Actions step checking `aapt2 dump permissions` on the built APK to prove `INTERNET` is never accidentally introduced.
- **JVM Unit Test Suite:** Add `app/src/test/` JUnit tests for `ShieldEngine` (normal tower-reconnect burst vs. rotating-sender flood vs. Expect-OTP override vs. fraud-smokescreen alert).
