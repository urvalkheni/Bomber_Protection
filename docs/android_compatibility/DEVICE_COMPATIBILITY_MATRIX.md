# Android & OEM Compatibility Matrix

This matrix explicitly separates **source/JVM verification** from **emulator** and **physical-device** verification. No untested OEM or Android version is claimed as verified.

## 1. Android API Level Matrix

| Android Version (API) | Key Platform Behavior | Implementation Status | Verification Status |
| :--- | :--- | :--- | :--- |
| **Android 8.0–9 (API 26–28)** | Legacy `ACTION_CHANGE_DEFAULT` SMS role; notification channels required (`IMPORTANCE_HIGH`/`DEFAULT`) | Implemented (`MainActivity`, notifiers) | Source inspection only |
| **Android 10–11 (API 29–30)** | `RoleManager.ROLE_SMS` & `ROLE_CALL_SCREENING`; `CallScreeningService.setSilenceCall()` | Implemented (`MainActivity`, `ShieldCallScreeningService`) | Source inspection; Robolectric SDK 34 pending CI |
| **Android 12–12L (API 31–32)** | `android:exported` explicit; `FLAG_IMMUTABLE` on `PendingIntent`; `dataExtractionRules` | Implemented (`AndroidManifest.xml`, notifiers) | Source inspection |
| **Android 13 (API 33)** | Runtime `POST_NOTIFICATIONS` permission | Implemented (`MainActivity`, notifiers) | Source inspection |
| **Android 14 (API 34)** | Current `targetSdk 34`; background execution limits | Implemented | Source inspection |
| **Android 15+ (API 35+)** | Sensitive OTP notification redaction (`NotificationListenerService`); Android 16 (API 36) Keystore & Room | Implemented (`CompanionProtectionPolicy` burst fallback, `QuarantineCrypto`) | `E3` JVM tests (`CompanionProtectionPolicyTest`); `E5` partial on Android 16 API 36 (`23122PCD1I`): Keystore/Room/Erase instrumentation + `MainActivity` launch & `RequestRoleActivity` verified; fresh Phase 24+ APK build & full SMS/call-screening flows pending `platforms/android-34` |

## 2. OEM Compatibility Matrix

| OEM / ROM | Known Behavior / Risk | Mitigation Implemented | Verification Status |
| :--- | :--- | :--- | :--- |
| **Google Pixel (AOSP)** | Reference Android SMS role & notification behavior | Standard `ROLE_SMS` + `ROLE_CALL_SCREENING` | **Not yet verified on physical device** |
| **Xiaomi / HyperOS / MIUI** | Vendor SMS notification leaks & aggressive background process kill | `OemSmsNotificationListenerService` (scoped), `BLOCKED→QUARANTINED`, `DeviceCapabilityDiagnostics` Autostart/Battery guidance | **`E5` partial (`23122PCD1I` / `garnetp_in`, HyperOS `V816`, Android 16 / API 36):** Installed `v3.0.0` (`versionCode=3`) launches cleanly (`WaitTime=1151ms`, PID `9466`, 0 `AndroidRuntime:E` crashes, 0 `INTERNET` permission), opens `RequestRoleActivity`; Phase 23 `QuarantineKeystoreDeviceTest` (3 tests) passed. Full SMS-role, OEM notification, call-screening, tile, and reboot flows remain unverified (`E4/E5 pending`). |
| **Samsung / One UI** | Sleeping / Deep Sleeping app restrictions | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |
| **Oppo / ColorOS & Realme** | Auto-launch & background restrictions | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |
| **Vivo / Funtouch / OriginOS** | Background power-consumption throttling | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |

## 3. Operating Modes

| Mode | Capabilities | Limitations |
| :--- | :--- | :--- |
| **`FULL_DEFAULT_SMS`** | Full `SMS_DELIVER` interception, `Telephony.Sms.Inbox` persistence, quarantine/restore, template/entropy/critical-alert analysis | **SMS-only:** Requires user to set `SMS Shield` as Default SMS App; MMS downloading/filtering and RCS chats are unsupported under zero-`INTERNET` constraints |
| **`COMPANION_NOTIFICATION`** | Preserves existing SMS app; cancels correlated or multi-sender Android 15+ redacted burst notifications | Cannot intercept `SMS_DELIVER` or quarantine raw SMS bodies; reduced fidelity |
