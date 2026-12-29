# Phase 25 — Layered Test Architecture, Traceability & CI Hardening

The branch `stabilization/phase-25-test-architecture` starts from Phase 24 (`aa99233`).

## Changes & Coverage

| Area | Change and verification |
| --- | --- |
| Property-based & performance regression suite | Added `PropertyAndPerformanceRegressionTest` in `shield-core` covering deterministic normalization/hashing across 300 randomized inputs, Shield-OFF & whitelisted-sender invariants, randomized OTP/CSV-formula redaction invariants, and a 2,000-message mixed flood throughput budget. |
| `shield-core` JaCoCo coverage | Added `jacoco` + `jacocoTestReport` (XML + HTML) to `shield-core/build.gradle`. Observed `:shield-core` coverage: **85.7% lines** (1,203 covered / 201 missed), **84.5% instructions** (5,788 / 1,063), **70.2% branches** (653 / 277), **81.2% methods** (173 / 40). |
| CI hardening | Updated `.github/workflows/android-ci.yml` to run `:shield-core:jacocoTestReport`, `:app:testDebugUnitTest`, `:app:jacocoTestReport`, `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and `:app:assembleRelease`, and upload JaCoCo reports as artifacts. Updated `.github/workflows/security-checks.yml` to include `stabilization/**` branches. |
| Requirements-to-tests traceability | Created `Stabilization/25_Test_Architecture/TRACEABILITY_MATRIX.md` mapping all 18 production workflows to test layers, exact test classes/methods, and E0–E5 evidence levels. |

## Verification

- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test :shield-core:jacocoTestReport --rerun-tasks --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`: **BLOCKED** in this environment because `ANDROID_HOME` / `local.properties` is not configured and Android SDK platform `android-34` is not installed locally.

## Limits

Because Android SDK `platforms/android-34` is unavailable locally, `:app` Robolectric unit tests, `:app` JaCoCo report, Android lint, and `assembleDebugAndroidTest` could not be executed locally. Runtime-dependent UI, OEM, and call-screening workflows remain explicitly marked as `E4/E5 pending` in `TRACEABILITY_MATRIX.md`.
