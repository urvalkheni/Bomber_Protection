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
| **Android 15+ (API 35+)** | Sensitive OTP notification redaction (`NotificationListenerService`) | Implemented (`CompanionProtectionPolicy` burst fallback) | JVM unit tests (`CompanionProtectionPolicyTest`); device/emulator pending |

## 2. OEM Compatibility Matrix

| OEM / ROM | Known Behavior / Risk | Mitigation Implemented | Verification Status |
| :--- | :--- | :--- | :--- |
| **Google Pixel (AOSP)** | Reference Android SMS role & notification behavior | Standard `ROLE_SMS` + `ROLE_CALL_SCREENING` | **Not yet verified on physical device** |
| **Xiaomi / HyperOS / MIUI** | Vendor SMS notification leaks & aggressive background process kill | `OemSmsNotificationListenerService` (scoped), `BLOCKED→QUARANTINED`, `DeviceCapabilityDiagnostics` Autostart/Battery guidance | **Not yet verified on physical device** |
| **Samsung / One UI** | Sleeping / Deep Sleeping app restrictions | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |
| **Oppo / ColorOS & Realme** | Auto-launch & background restrictions | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |
| **Vivo / Funtouch / OriginOS** | Background power-consumption throttling | `DeviceCapabilityDiagnostics` guidance + persistent Room state recovery | **Not yet verified on physical device** |

## 3. Operating Modes

| Mode | Capabilities | Limitations |
| :--- | :--- | :--- |
| **`FULL_DEFAULT_SMS`** | Full `SMS_DELIVER` interception, `Telephony.Sms.Inbox` persistence, quarantine/restore, template/entropy/critical-alert analysis | Requires user to set `SMS Shield` as Default SMS App |
| **`COMPANION_NOTIFICATION`** | Preserves existing SMS app; cancels correlated or multi-sender Android 15+ redacted burst notifications | Cannot intercept `SMS_DELIVER` or quarantine raw SMS bodies; reduced fidelity |
