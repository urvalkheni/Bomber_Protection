# Phase 03 Report — SMS Delivery & Android Lifecycle Reliability

- **Phase:** `03 — SMS Delivery & Android Lifecycle Reliability`
- **Branch:** `fix/sms-delivery-reliability`
- **Starting Commit:** `1c1099d` (`test/shield-engine-baseline`)

## 1. Confirmed Issues Addressed
- `F-001`: `ALLOW`ed SMS were not persisted to `Telephony.Sms.Inbox`.
- `F-002`: No standard notification was posted for `ALLOW`ed SMS.
- `F-003`: `OemSmsNotificationListenerService` cancelled all SMS-like notifications unconditionally when Shield was ON.
- `F-004`: `ShieldDatabase` used `.allowMainThreadQueries()` and `SmsReceiver`/`MainActivity`/`AttackLogActivity` executed DB/Contacts work synchronously on the main thread.
- `F-008`: `ShieldEngine.evaluateOtpDecision` destructively deleted prior primary OTPs from `Telephony.Sms.Inbox`.
- `F-018`: `SmsNotificationSuppressor` swept IDs `0..20` on the app's own `NotificationManager`.

## 2. Changes Implemented
- **Inbox Persistence & Deduplication:** Added [SmsInboxWriter.java](../../app/src/main/java/com/smsshield/bomberprotection/SmsInboxWriter.java) with a bounded 200-entry `LinkedHashMap` + `Telephony.Sms.Inbox` query guard (10s window) to prevent duplicate insertions.
- **Legitimate SMS Notifications:** Added [IncomingSmsNotifier.java](../../app/src/main/java/com/smsshield/bomberprotection/IncomingSmsNotifier.java) on channel `incoming_sms_channel`.
- **Fail-Open Delivery Coordinator & Bounded Async Receiver:** Added [AppExecutors.java](../../app/src/main/java/com/smsshield/bomberprotection/AppExecutors.java) (`ArrayBlockingQueue<>(200)` + `io()` executor) and [SmsDeliveryCoordinator.java](../../app/src/main/java/com/smsshield/bomberprotection/SmsDeliveryCoordinator.java). Updated [SmsReceiver.java](../../app/src/main/java/com/smsshield/bomberprotection/SmsReceiver.java) to use `goAsync()` with guaranteed `PendingResult.finish()` and fail-open overflow/error handling, removing unsupported `abortBroadcast()` assumptions for `SMS_DELIVER`.
- **Scoped Notification Suppression:** Added [SuppressedNotificationRegistry.java](../../app/src/main/java/com/smsshield/bomberprotection/SuppressedNotificationRegistry.java) (30s TTL, 200-entry cap) and updated [OemSmsNotificationListenerService.java](../../app/src/main/java/com/smsshield/bomberprotection/OemSmsNotificationListenerService.java) to cancel only correlated suppressed notifications. Removed brute-force `0..20` ID sweep from [SmsNotificationSuppressor.java](../../app/src/main/java/com/smsshield/bomberprotection/SmsNotificationSuppressor.java).
- **Non-Destructive OTP Override:** Removed `removePriorPrimaryOtpFromInbox(...)` calls from `ShieldEngine.evaluateOtpDecision`.
- **Off-Main-Thread Room:** Removed `.allowMainThreadQueries()` from [ShieldDatabase.java](../../app/src/main/java/com/smsshield/bomberprotection/ShieldDatabase.java), updated `MainActivity.refreshStats()` and `AttackLogActivity` to use `AppExecutors.io()` + `AppExecutors.mainThread()`, and made `AttackLogStore.restoreQuarantined()` idempotent.

## 3. Verification & Actual Results
- `./gradlew projects --no-daemon`: **PASS** (`BUILD SUCCESSFUL`).
- Unit/Robolectric execution (`./gradlew testDebugUnitTest`): **Blocked locally** (no `ANDROID_HOME` Android SDK on host; configured to run in GitHub Actions `android-ci.yml`).
- Source inspection confirms zero `.allowMainThreadQueries()`, fail-open delivery paths, and scoped notification cancellation.

## 4. Remaining Limitations
- Full device/emulator verification (`SMS_DELIVER` under `ROLE_SMS`, dual-SIM `sub_id`, HyperOS notification behavior) remains pending until tested on an Android emulator/device.
- `ShieldEngine` sliding windows remain in-memory until Phase 05 (`feat/persistent-engine-state`).

## 5. Commit Status
- Committed on branch `fix/sms-delivery-reliability` (not merged into `main`).
