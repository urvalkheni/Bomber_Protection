# Phase 20 — Baseline execution

- Initial branch `main` at `f64b2af8a8e3d72ec6071eb0d28e2521e89093c5`. Audit work is on `audit/20-independent-audit`.
- The initial combined Gradle run could not write the wrapper lock in the read-only Gradle cache. Reissued with the preinstalled Java 17 runtime and approved cache access.
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon` then failed during Android task dependency resolution with `SDK location not found`. No Android compiler, Robolectric, lint or APK result was produced.
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test --no-daemon --offline` succeeded with tasks up to date. Independent compilation with `javac --release 17` followed by JUnitCore executed **36/36** tests successfully.
- Source inspection identifies an independent compiler error in `SmsDeliveryCoordinator.deliverFailOpen`. The variable `decision` is local to `handleIncomingSms` and is unavailable to the error handler.
- Replayed the six checked-in TSVs through the freshly compiled engine using `evaluate_benchmarks.run_mode`. Both static and adaptive modes reproduced TP 77, FN 14, TN 54, FP 0 and critical preservation 2/2. Recall was 84.62%, F1 was 91.67%. This counts each event independently and separately requires a critical-alert flag for critical messages. Android delivery latency and real-world accuracy remain untested.
- `adb devices -l` with approved access returned an empty list. ADB is installed. No emulator executable or Android 34 platform was found in the installed SDK paths.

## Compiler reproduction after SDK provisioning

A fresh temporary copy of `f64b2af` was extracted with `git archive`. With the complete JDK 17 and Android SDK 34, `:app:compileDebugJavaWithJavac --offline --no-daemon -Pandroid.builder.sdkDownload=false` reached Javac and returned four `cannot find symbol: variable decision` diagnostics at lines 92 and 96–98. Android resources and the debug manifest processed successfully before the failure. This reproduces the baseline defect and leaves Android qualification to Phase 21.

The GitHub Actions log for run 51594990156 shows a second baseline blocker before Gradle: the SDK setup action asked `sdkmanager` for the unavailable legacy `tools` package. The audit was finalized on `stabilization/phase-20-audit`.
