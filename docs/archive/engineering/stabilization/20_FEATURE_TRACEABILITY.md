# Phase 20 — Feature traceability

E0 means missing or disconnected. E1 means source implementation. E2 means verified compilation. E3 means automated behavioral tests passed. E4 means emulator verification. E5 means authorized physical-device verification. Apply the levels independently to each layer.

| Prior phase | Live path or artifact | Baseline evidence |
| --- | --- | --- |
| 00 | Original audit and 18 findings | [Independent revalidation](20_VALIDATED_FINDINGS.json) |
| 01 | Wrapper, CI and APK permission scripts | Wrapper executes. Permission script has no baseline APK to inspect. |
| 02 | JUnit and Robolectric test sources | E3 core. Android execution blocked. |
| 03 | `SMS_DELIVER → SmsReceiver → SmsDeliveryCoordinator → SmsInboxWriter → IncomingSmsNotifier` | E1 Android. Recovery contains an invalid reference. Overflow runs synchronously on the submitting thread. |
| 04 | `ShieldEngine → CoreShieldEngine`; Android supplies persistence and trust ports | E3 core, E1 adapter. |
| 05 | Engine hydration and snapshots via AndroidStateRepository; journal replay from MainActivity | E3 core snapshot behavior, E1 Android storage and recovery. |
| 06 | Sender/text normalization, template matching, rolling rate and rotation signals | E3 core. |
| 07 | OTP grouping and selection, opt-in Expect OTP, whitelist and spaced learned trust | E3 core policy, E1 Android UI and storage. |
| 08 | Critical classification overrides suppression; delivery posts a fraud alert if enabled | E3 core, E1 notification. Reporting shortcuts E0. |
| 09 | Call screening role and service → CallScreeningPolicy → masked Room event | E3 policy, E1 Android service. |
| 10 | Per-SIM AnomalyDetector updates in the JVM; Android supplies lockscreen state | E3 adaptive logic. Persisted per-SIM baseline E0. |
| 11 | Campaign IDs, fingerprints, grouped quarantine and redacted exports | E1 Android, E3 helper tests. Incident lifecycle and scheduled retention E0. |
| 12 | Private FileProvider exports, backup exclusions and data wipe UI | E1 Android. Storage encryption E0. |
| 13 | Diagnostics and scoped OEM notification listener, companion redacted alert handling | E3 companion policy, E1 Android integration. |
| 14 | Main screen, tile, Inbox → Conversation and Compose → SmsSender; headless reply uses same sender | E1 Android. MMS and RCS E0. |
| 15 | Offline six-scenario replay | E3 replay, 145 synthetic events reproduced. |
| 16 | Competitor research and comparison runner | Repository artifacts. Results do not establish on-device parity. |
| 17 | Offline ML experiment | Research artifacts. E0 in the app. |
| 18 | Previous audit and release gates | Baseline source contradicts some closure claims. Android verification remains open. |
| 19 | Version metadata, R8 configuration, release workflow, checksum and dependency inventory | E1 configuration. No signed artifact or device evidence in this review. |

## Decision and recovery details

- `ALLOW` proceeds to the Android inbox. Notification selection depends on the evaluated decision. The engine bypasses filtering when Shield is off.
- Suppressed actions skip the inbox, record a suppression match for the notification listener, write a forensic row and may show a filtered-OTP notification. The logs UI restores only quarantined entries through the inbox writer.
- The journal writes `PENDING` before evaluation. The normal path updates it to `DELIVERED` even if the writer returns false. That result also represents provider failure, so a failed insertion can be mistaken for a duplicate.
- `MainActivity` schedules a reconciliation pass on resume. The reconciler checks old pending rows against the system inbox. It currently marks them delivered after its insertion attempt without distinguishing failure.
- The companion service observes matching notification sources and uses a redacted-alert burst policy. The existing messaging app retains message storage.
- Settings exposes the erase action, which clears Room, selected preferences and private export files. In-memory state and concurrent writes require separate verification.
