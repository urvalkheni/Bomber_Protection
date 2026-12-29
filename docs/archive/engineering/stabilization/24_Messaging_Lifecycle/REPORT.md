# Phase 24 — Messaging & Lifecycle Correctness Audit

The branch `stabilization/phase-24-messaging-lifecycle` starts from Phase 23 (`6da84fb`).

## Messaging & Lifecycle Fixes

| Area | Change and verification |
| --- | --- |
| Receiver queue overflow | `SmsReceiver.SMS_EXECUTOR` overflow handler (`handleOverflow`) now dispatches `SmsDeliveryCoordinator.deliverFailOpen(...)` to `AppExecutors.io()` instead of running Room database queries on the main broadcast thread, with a non-Room `SmsInboxWriter.write` + `IncomingSmsNotifier` fallback if the IO executor rejects. `PendingResult.finish()` is invoked in `finally` after the async path completes. |
| Carrier timestamp & SIM context preservation | `SmsReceiver.onReceive` extracts `messages[0].getTimestampMillis()` (`smsTimestampMs`) alongside `simContext` and `subId`, passing them through `SmsTask` and `SmsDeliveryCoordinator.handleIncomingSms(...)` / `deliverFailOpen(...)` so fail-open records preserve `simContext` instead of hardcoding `"sim_unknown"`. |
| Inbox deduplication precision | `SmsInboxWriter.buildDedupKey` now hashes `sender`, `subId`, `timestampMs`, and `body`, and `existsExactInInbox` checks exact `Telephony.Sms.DATE` and `SUBSCRIPTION_ID` when present. Duplicate OS broadcast retries are still skipped, while distinct identical messages (e.g., `"OK"` 2 seconds apart or across different SIMs) are delivered. |
| Lifecycle & fault-injection tests | Updated `SmsReceiverAndLifecycleTest.smsDeliveryCoordinator_persistsAllowedSmsAndPreventsExactDuplicatesOnly` and added `queueOverflow_deliversFailOpenOffMainThreadAndFinishesPendingResult` to verify off-main-thread overflow handling, `PendingResult.finish()`, and SIM/timestamp-aware deduplication. |

## Verification

- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test --rerun-tasks --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`: **BLOCKED** in this environment because `ANDROID_HOME` / `local.properties` is not configured and Android SDK platform `android-34` is not installed locally (`/usr/lib/android-sdk` contains only `build-tools` and `platform-tools`).

## Limits

Because Android SDK `platforms/android-34` is unavailable locally, the `:app` Robolectric suite, Android lint, and APK assembly for Phase 24 changes have not yet been compiled or executed on this machine.
