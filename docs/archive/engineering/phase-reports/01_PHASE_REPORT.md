# Phase 01 Report — Build System & Engineering Foundation

- **Phase:** `01 — Build System & Engineering Foundation`
- **Branch:** `chore/build-foundation`
- **Starting Commit:** `62c5538` (`audit/baseline-verification`)

## 1. Existing Implementation Discovered
- `build.gradle` used AGP `8.5.0`, `app/build.gradle` targeted `compileSdk 34`, `minSdk 26`, `targetSdk 34`, Java 17, with hardcoded dependency versions.
- No Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/`) existed.
- `.github/workflows/build-debug-apk.yml` invoked `gradle assembleDebug` directly.
- `.gitignore` did not exclude `build_log.txt`, `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `*.csv`, `*.db`, or `exports/`.

## 2. Confirmed Issues Addressed
- `F-006` (partial): Missing Gradle Wrapper, missing dependency version catalog, missing APK permission/signature verification scripts, and missing project governance/ADR docs.

## 3. Changes Implemented
- Added **Gradle 8.7 Wrapper**: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`.
- Added **Version Catalog** (`gradle/libs.versions.toml`) pinning AGP `8.5.0`, `appcompat:1.7.0`, `material:1.12.0`, `constraintlayout:2.1.4`, `room:2.6.1`, and `junit:4.13.2`; updated `build.gradle` and `app/build.gradle` (preserving `compileSdk 34`, `targetSdk 34`, `minSdk 26`).
- Hardened `.gitignore` against build logs, compiled APKs/AABs, keystores/secrets, and exported datasets.
- Added `tools/apk_verification/verify_permissions.sh` (`aapt2 dump permissions` zero-network gate) and `tools/apk_verification/verify_signature.sh` (`sha256sum` + `apksigner`).
- Added `.github/workflows/android-ci.yml` and `.github/workflows/security-checks.yml`; updated `.github/workflows/build-debug-apk.yml` to use `./gradlew`.
- Added governance & documentation: `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`, `CHANGELOG.md`, `ROADMAP.md`, and 3 ADRs in `docs/adr/`, plus updated `README.md` build instructions.

## 4. Architectural Decisions
- Kept Java 17 and Groovy Gradle DSL (ADR `0001`).
- Enforced zero `INTERNET` and Wi-Fi/network permissions in CI (ADR `0002`).
- Documented `ROLE_SMS` vs. future Companion Mode boundary (ADR `0003`).

## 5. Verification & Actual Results
- `./gradlew --version`: **PASS** — Gradle 8.7 on JVM `17.0.21.1`.
- `./gradlew projects --no-daemon`: **PASS** — `BUILD SUCCESSFUL in 29s` (AGP `8.5.0` + `libs.versions.toml` resolved `:app`).
- `./tools/apk_verification/verify_permissions.sh /tmp/hunt_artifacts/apks/anti-sms-bomb.apk`: **PASS** — `/usr/bin/aapt2` verified zero forbidden network permissions.
- `./tools/apk_verification/verify_signature.sh /tmp/hunt_artifacts/apks/anti-sms-bomb.apk`: **PASS** — SHA-256 computed (`apksigner` not installed on host).
- `./gradlew assembleDebug --no-daemon`: **Blocked locally** — `SDK location not found` (`ANDROID_HOME` not installed on this host). CI workflows install Android SDK 34 automatically.

## 6. Remaining Limitations
- Full APK compilation (`assembleDebug` / `assembleRelease` / `testDebugUnitTest`) requires an Android SDK (`ANDROID_HOME` with `platforms;android-34` and `build-tools;34.0.0`) locally or in GitHub Actions CI.
- Application source code and detection behavior remain unchanged.

## 7. Commit Status
- Committed on branch `chore/build-foundation` (not merged into `main`).
