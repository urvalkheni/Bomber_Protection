# Phase 02 Report — Testing & Regression Infrastructure

- **Phase:** `02 — Testing & Regression Infrastructure`
- **Branch:** `test/shield-engine-baseline`
- **Starting Commit:** `542de34` (`chore/build-foundation`)

## 1. Existing Implementation Discovered
- `app/src/test/` and `app/src/androidTest/` did not exist (`0` tests).
- `ShieldEngine` already accepted `nowMs` in `evaluate()`, but stored sliding windows and `currentEscalation` in `static` fields with no reset hook.
- `SettingsStore` used `System.currentTimeMillis()` directly in `Expect OTP` window methods.
- `ShieldDatabase.MIGRATION_1_2` was `private`.

## 2. Changes Implemented
- **Gradle & Coverage (`gradle/libs.versions.toml`, `app/build.gradle`, `.github/workflows/android-ci.yml`):**
  - Added `robolectric:4.13`, `androidx.test:core:1.6.1`, `androidx.room:room-testing:2.6.1`, `mockito-core:5.14.2`.
  - Enabled `enableUnitTestCoverage`, `includeAndroidResources = true`, `returnDefaultValues = true`, and `jacocoTestReport` task (wired into `android-ci.yml`).
- **Behavior-Preserving Test Seams:**
  - `ShieldEngine.resetForTest()` (package-private) to isolate static sliding-window/escalation state between tests.
  - `SettingsStore.Clock` + `setClockForTest()` / `resetClockForTest()` (package-private) for deterministic `Expect OTP` expiration testing.
  - `ShieldDatabase.MIGRATION_1_2` made package-private + `ShieldDatabase.resetForTest()`.
- **Test Suites (`app/src/test/java/com/smsshield/bomberprotection/`):**
  - `SyntheticSmsFixtures.java`: Reusable synthetic normal, reconnect-burst, and rotating-sender DLT flood fixtures.
  - `ShieldEngineCharacterizationTest.java`: 9 tests covering Shield OFF, normal traffic, reconnect bursts, rotating-sender flood escalation, primary OTP late override, `Expect OTP` deterministic expiration, contacts-only mode, null/empty/Unicode inputs, and `F-016` auto-trust characterization.
  - `AttackLogStoreAndDatabaseTest.java`: 4 tests covering `MIGRATION_1_2` schema/data preservation, 200-item log trimming & OTP grouping, CSV/JSON export, and `restoreQuarantined` safety.
  - `SmsReceiverAndLifecycleTest.java`: 2 tests covering `SMS_RECEIVED` ignore behavior and `F-003` notification listener characterization.

## 3. Verification & Actual Results
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew projects --no-daemon`: **PASS** (Gradle 8.7 + JaCoCo + updated `app/build.gradle` configured cleanly).
- `./gradlew testDebugUnitTest --no-daemon`: **Blocked locally** — `ANDROID_HOME` Android SDK is not installed on this host (documented in Phase 00/01). Tests are ready to execute in GitHub Actions CI (`android-ci.yml`).

## 4. Remaining Limitations
- Tests have not yet been executed against Android SDK 34 locally due to missing `ANDROID_HOME`; CI execution on GitHub Actions will run `testDebugUnitTest jacocoTestReport`.
- Detection thresholds and application behavior were **not** altered.

## 5. Commit Status
- Committed on branch `test/shield-engine-baseline` (not merged into `main`).
