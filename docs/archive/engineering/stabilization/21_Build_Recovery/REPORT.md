# Phase 21 — Android build recovery

**Branch** `stabilization/phase-21-build-recovery` from the verified Phase 20 audit commit. Baseline compiler evidence is in [Phase 20 build status](../20_BUILD_STATUS.md).

- Reused the verified mobile build fix for SDK setup and removed the out-of-scope decision from the unevaluated delivery path. Inbox recovery posts an ordinary SMS notification after a successful insert. Evaluated messages still use their actual fraud classification.
- The inbox writer now distinguishes a successful insert, an already-present row, and a failed write. Failed writes leave the delivery journal pending. Reconciliation completes the row only after it can confirm delivery.
- Added a provider-failure regression. Android tests now use an in-memory SMS provider for provider-dependent assertions and use a worker for tests that touch Room. Replaced a Java method missing from the Android 34 compile SDK in the export test.
- Android CI includes stabilization branches and checks the debug signature separately from permissions on the intentionally unsigned release build.

## Verified

- `:shield-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --continue --offline --no-daemon -Pandroid.builder.sdkDownload=false` succeeded with JDK 17 and Android SDK 34.
- JVM tests: 36 passed. Android unit tests: 18 passed, including the new fail-open regression.
- Android resources, manifest merging, Room generated sources, Java compilation, and debug APK assembly completed.
- `:app:assembleRelease` completed with R8 and produced the unsigned release APK. Its permission check passed.
- The debug APK passed the repository permission check. No network permissions were added.
- Lint ran with the existing non-fatal configuration and reported four existing ChromeOS findings about the implicit telephony feature requirement. A strict lint gate and device-scope decision are still tracked for Phase 25.
- One USB test phone was visible via ADB. No packages or settings were changed. Physical verification is deferred to the planned device phase.

The pre-existing staged deletion and untracked planning and research files are outside this phase's commit.
