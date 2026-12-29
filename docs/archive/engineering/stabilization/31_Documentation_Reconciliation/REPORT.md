# Phase 31 — Documentation Reconciliation

The branch `stabilization/phase-31-docs-reconciliation` starts from Phase 30 (`631bc45`).

## Reconciled Documents

- **`CURRENT_SYSTEM_REPORT.md`:** Replaced stale placeholder/template content with an authoritative V3 system report covering `shield-core` + `app` architecture, Full SMS-only vs Companion Protection vs Call Screening modes, AES-256-GCM Keystore quarantine encryption, metadata-only exports, actual Phase 25–27 benchmark & JaCoCo numbers, `E5` partial Android 16 device verification, and explicit `platforms/android-34` / emulator blockers.
- **`README.md`:** Removed obsolete claims (`allowMainThreadQueries`, raw `"body"` in JSON exports, compatibility-stub descriptions for `ComposeSmsActivity`/`HeadlessSmsSendService`, and outdated TODOs) and documented SMS-only / MMS / RCS scope.
- **Preserved folders:** `docs/`, `Hunt/`, `Upgradation_Plan/`, `Audit/`, `Final_Audit/`, and `Stabilization/` preserved intact.

## Verification

- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`: **BLOCKED** locally by missing `ANDROID_HOME` / `platforms/android-34`.
