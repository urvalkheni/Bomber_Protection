# Phase 28 — Android Emulator & Physical Device Validation

The branch `stabilization/phase-28-device-validation` starts from Phase 27 (`c25a8a8`).

## Environment & Tooling Inspection

- **Local Android SDK (`/usr/lib/android-sdk/`):** Only `build-tools` and `platform-tools` (`adb`) are installed. `emulator`, `sdkmanager`, `avdmanager`, and `platforms/android-34` are **not installed** on this machine.
- **Connected Physical Device (`adb devices -l`):** `ebb782d9` — Xiaomi `23122PCD1I` (`garnetp_in`), HyperOS `V816`, Android `16` (API `36`).

## Verification Results

### 1. Physical Device (`ebb782d9`, `E5` partial)
- **Installed Package Inspection (`adb -s ebb782d9 shell dumpsys package com.smsshield.bomberprotection`):**
  - `versionCode=3`, `versionName=3.0.0`, `minSdk=26`, `targetSdk=34`, installed `2026-12-24 21:25:05`.
  - **Zero `android.permission.INTERNET`** declared.
- **Launch & Onboarding Verification (`adb -s ebb782d9 shell am start -W -n com.smsshield.bomberprotection/.MainActivity`):**
  - `Status: ok`, `WaitTime: 1151ms`, immediately presented `com.google.android.permissioncontroller/.role.ui.RequestRoleActivity`.
  - Process running (`pidof com.smsshield.bomberprotection` -> `9466`), with **0** `AndroidRuntime:E` crashes in `logcat`.
- **Previously Verified on Same Device (Phase 23):** 3 instrumentation tests in `QuarantineKeystoreDeviceTest` passed under `com.smsshield.bomberprotection.phase23test` (Keystore AES-GCM, Room 7→8 migration, local erasure).

### 2. Source Build & Emulator (`E2` / `E4` blocked locally)
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`: **BLOCKED** by missing `ANDROID_HOME` / `platforms/android-34`.
- **Android Emulator (`E4`):** **BLOCKED** (`emulator`, `sdkmanager`, and `avdmanager` are not installed locally).

## Unresolved Blockers & Unverified Scenarios

Because `platforms/android-34` and the Android emulator are unavailable on this host, a fresh APK incorporating Phases 24–27 could not be compiled or installed here, and the following runtime scenarios remain **explicitly unverified**:
- Fresh Phase 24+ APK build/install (`:app:assembleDebug`)
- Interactive Default SMS role acquisition, Full Protection vs Companion Protection live SMS/MMS delivery, notification listener cancellation, Expect OTP UI, Fraud-alert UI, Call-screening role (`ShieldCallScreeningService`), Quick Settings tile, Settings persistence, process kill/reboot recovery, permission revocation, and large synthetic UI history rendering
- Google Pixel (AOSP), Samsung (One UI), Oppo (ColorOS/Realme), Vivo (Funtouch/OriginOS), and Android 8–14 emulators/devices

## Acceptance Status

- Installed APK launch, zero-`INTERNET` permission, `RequestRoleActivity` onboarding, and crash-free execution verified on physical Android 16 / HyperOS `V816` (`23122PCD1I`).
- `docs/android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md` updated to separate verified (`E5` partial on Android 16 / Xiaomi HyperOS) from unverified/blocked environments.
- Full `E4` emulator validation and full `E5` Phase 24+ runtime validation remain **blocked** until Android SDK `platforms/android-34` and emulator images are available.
