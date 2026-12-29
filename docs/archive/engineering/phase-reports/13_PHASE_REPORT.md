# Phase 13 Report — Android & OEM Compatibility

- **Phase:** `13 — Android & OEM Compatibility`
- **Branch:** `compat/android-oem-hardening`
- **Starting Commit:** `b1a0f29` (`security/privacy-hardening`)

## 1. Changes Implemented
- **`CompanionProtectionPolicy` (`shield-core/policy/CompanionProtectionPolicy.java`):**
  - Models `ProtectionMode` (`FULL_DEFAULT_SMS`, `COMPANION_NOTIFICATION`).
  - Handles Android 15+ OS-redacted notifications conservatively: requires `>= 5` redacted notifications across `>= 4` distinct senders within 120s before suppressing, so single-sender redacted chats are never cancelled.
- **Device Diagnostics & Health (`app/DeviceCapabilityDiagnostics.java`):**
  - Reports API level, `OemFamily` (`XIAOMI_HYPEROS`, `SAMSUNG_ONEUI`, `OPPO_COLOROS`, `REALME`, `VIVO`, `GOOGLE_PIXEL`, `GENERIC_AOSP`), `ROLE_SMS`, `ROLE_CALL_SCREENING`, `READ_CONTACTS`, `POST_NOTIFICATIONS`, `NotificationListenerService`, battery optimization status, `effectiveMode`, `HealthStatus`, and user-guided OEM instructions.
- **Scoped Listener Companion Integration (`OemSmsNotificationListenerService.java`, `SettingsStore.java`):**
  - Preserves strict `SuppressedNotificationRegistry` correlation in `FULL_DEFAULT_SMS` mode and enables `CompanionProtectionPolicy` redacted-burst fallback in `COMPANION_NOTIFICATION` mode.
- **Documentation & Tests:**
  - Added `docs/android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md` (explicitly marking untested OEMs/devices as not yet verified).
  - Added `CompanionProtectionPolicyTest.java` (3 tests).

## 2. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL` — all **36** pure-JVM tests passed).
- Physical device & emulator OEM verification: **Not yet verified** (explicitly documented in `DEVICE_COMPATIBILITY_MATRIX.md`).

## 3. Commit Status
- Committed on branch `compat/android-oem-hardening` (not merged into `main`).
