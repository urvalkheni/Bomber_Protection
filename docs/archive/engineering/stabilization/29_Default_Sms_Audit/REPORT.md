# Phase 29 — Default SMS App Feasibility, MMS & RCS Limitations Audit

The branch `stabilization/phase-29-default-sms-audit` starts from Phase 28 (`1a04bb2`).

## Component Audit

| Component | Observed Behavior | Limitations / Risks |
| --- | --- | --- |
| `InboxActivity` & `ConversationActivity` | Reads `Telephony.Sms.CONTENT_URI` off the main thread (`AppExecutors.io()`), bounded to 200 threads / 100 messages per thread, preserving existing SMS history. | SMS-only (`Telephony.Sms`); does not query or render `Telephony.Mms` parts. |
| `SmsSender` & `ComposeSmsActivity` | Checks `SEND_SMS`, divides long messages (`divideMessage` + `sendMultipartTextMessage`), and writes to `Telephony.Sms.Sent.CONTENT_URI`. | Uses default `SmsManager` without per-SIM `createForSubscriptionId(subId)` selection or `sentIntent`/`deliveryIntent` carrier failure callbacks. |
| `HeadlessSmsSendService` | Handles `ACTION_RESPOND_VIA_MESSAGE` off the main thread via `SmsSender.sendSms(...)`. | Subject to `SmsSender` SMS-only and single-SIM limitations. |
| `MmsReceiver` | Receives `WAP_PUSH_DELIVER` strictly to satisfy `RoleManager.ROLE_SMS` eligibility; logs unsupported status. | **Infeasible under zero-`INTERNET` privacy constraint:** Carrier MMS download (`SmsManager.downloadMultimediaMessage` / MMSC APN fetch) and `Telephony.Mms` persistence require network/MMSC access and full PDU/SMIL handling. |
| RCS Messaging | Not routed via `SMS_DELIVER_ACTION` or `Telephony.Sms`. | **Unsupported:** Android does not expose third-party RCS interception APIs to Default SMS apps. |

## Changes Implemented

- Updated `app/src/main/res/values/strings.xml` (`stats_template`) to disclose on the main dashboard that Full Protection is **SMS-only (MMS & RCS are not filtered; use Companion mode to keep your existing app for MMS/RCS)**.
- Updated `docs/android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md` (`FULL_DEFAULT_SMS` limitations) to document SMS-only scope and explicit MMS/RCS limitations.

## Verification

- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:test --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`: **BLOCKED** locally because `ANDROID_HOME` / `platforms/android-34` is not installed on this machine.

## Acceptance Status

- Default SMS role components audited; SMS-only scope, MMS infeasibility under zero-`INTERNET`, and RCS non-interception explicitly disclosed in UI strings and compatibility docs.
- `:app` compilation/lint verification of the updated `strings.xml` remains blocked locally until `platforms/android-34` is available.
