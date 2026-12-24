# Phase 22 — Production integration

**Branch** `stabilization/phase-22-integration`, based on the merged Phase 21 baseline in `main` (`18280ed`).

- The Android engine adapter records incidents for suppressed attack and lockdown decisions, groups them by SIM and template, and updates recovery and recurrence from Room. Idle incidents close on the next incident update or the scheduled maintenance pass.
- The Android state repository saves learned calm-rate aggregates and bounded recent samples and reloads them for each SIM. Detection keeps its cold baseline when the stored record is unavailable or invalid.
- Room migration 6 → 7 adds optional incident sender keys, lifecycle timestamps and baseline samples. The Android test opens a version 6 database through Room, validates the upgraded schema and verifies that an existing SMS log and baseline row survive.
- Application startup registers one reboot-persistent daily Android job. It expires local logs, incidents and completed journal entries and preserves pending deliveries. The manifest adds the boot permission required by persisted jobs. No network permissions were added.
- Attack Logs opens India-specific reporting options on demand. The intents open an editable SMS composer, dialer or browser and carry no message bodies or log attachments. [Department of Telecommunications reporting guidance](https://www.pib.gov.in/PressReleasePage.aspx?PRID=2240592&lang=2&reg=3)
- Engine recovery, delivery reconciliation, diagnostics and erasure already have live callers. Delivery recovery and data erasure retain separate hardening requirements in Phases 23–24.

## Verified

The full Gradle gate ran with JDK 17 and Android SDK 34. All 36 core and 22 Android unit tests passed, including persistence across an adapter and database reopen, incident closure and recurrence, retention job registration, pending delivery preservation, and the reporting intent boundaries. Lint ran under the existing configuration. The debug APK assembled and passed the no-network permission check.

Job execution after an actual device reboot and the activity-to-external-app transitions remain device validation items. The phase was verified in an isolated worktree. Lint retains four existing telephony compatibility findings under the non-fatal configuration.
