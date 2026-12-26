# Android Compatibility Summary

- **Configured SDKs:** `minSdk 26` (Android 8.0), `targetSdk 34` (Android 14), `compileSdk 34`.
- **Supported Modes:** `FULL_DEFAULT_SMS` (`ROLE_SMS`) and `COMPANION_NOTIFICATION` (`NotificationListenerService` + Android 15+ redacted burst fallback).
- **Optional Call Screening:** `ShieldCallScreeningService` (`ROLE_CALL_SCREENING` on API 29+, 1.5s fail-open deadline).
- **Diagnostics:** `DeviceCapabilityDiagnostics` reports role/permission/listener/battery status and OEM-specific guidance (HyperOS, One UI, ColorOS, Realme, Vivo) without bypassing Android security controls.
- **Physical Device Verification:** Not yet executed on physical Pixel/Xiaomi/Samsung hardware (explicitly documented in `docs/android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md`).
