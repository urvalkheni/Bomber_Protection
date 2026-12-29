# 06 — Android Compatibility Audit

- **SDK Targets (`app/build.gradle`):** `minSdk 26` (Android 8.0), `targetSdk 34` (Android 14), `compileSdk 34`.
- **Default SMS Role (`MainActivity.java:92-108`):** Uses `RoleManager.ROLE_SMS` on API 29+ (`Q`) and `Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT` on API 26–28.
- **Runtime Permissions (`MainActivity.java:78-90`):** Requests `READ_CONTACTS` and (on API 33+) `POST_NOTIFICATIONS`.
- **MIUI / HyperOS Handling:**
  - `ShieldEngine.isMiuiHyperOsDevice()` checks `Build.BRAND` / `Build.MANUFACTURER` for `xiaomi`, `redmi`, `poco` and converts `BLOCKED` → `QUARANTINED` (`miui_pipeline_resilience`).
  - `OemSmsNotificationListenerService` attempts to suppress leaked OEM notifications, but currently cancels *all* SMS-like notifications regardless of whether the message was `ALLOW`ed or suppressed (`F-003`).
- **Gaps:**
  - Android 15 (API 35) sensitive OTP notification redaction is unhandled.
  - No `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` guidance or background-kill state recovery (`F-005`).
  - No cross-broadcast multipart SMS reassembly in `SmsReceiver.java` (currently assumes all PDUs for a message arrive in a single `SMS_DELIVER` intent).
  - No `targetSdk 35/36` audit yet.
