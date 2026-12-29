# Roadmap

`Bomber_Protection` (`SMS Shield`) has completed Phases `00`–`33` (core v3.0 architecture, stabilization, security hardening, documentation consolidation, and workspace hygiene), targeting release candidate **`3.0.0-rc1`** (`versionName "3.0.0"`, `versionCode 3`).

## Completed Milestones (`00`–`33`)

- **V2 Baseline:** Heuristic rotating-sender detection, Room logging, quarantine/restore, `Expect OTP` intent window.
- **Reliability & Core Defense (Phases 01–09):** Gradle 8.7 Wrapper + CI, `SmsInboxWriter` (`Telephony.Sms.Inbox` + dedup), `goAsync()` bounded processing, pure-Java 17 `:shield-core` module, Room persistence & process-death recovery, Unicode/DLT normalization, fraud-smokescreen alerts, and `CallScreeningService` call-bombing defense.
- **Intelligence, Security & UX (Phases 10–14):** Adaptive traffic baselines, campaign incident grouping, AES-256-GCM Keystore quarantine encryption, metadata-only CSV/JSON exports, Android 8–16 & OEM compatibility, full SMS UI (`InboxActivity`, `ConversationActivity`, `ComposeSmsActivity`), and Quick Settings tile.
- **Research, Stabilization & Hygiene (Phases 15–33):** Synthetic traffic simulator & held-out benchmarks, 8-app comparative evaluation, documented negative ML baseline, OWASP MASVS/MASTG security audit, documentation reconciliation, and repository cleanup.

## Pending Before Stable `v3.0.0` Tag

1. **CI / SDK-34 Verification:** Pass `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, and `:app:assembleRelease` in an environment with Android SDK `platforms/android-34`.
2. **Multi-Device & Emulator (`E4`/`E5`) Qualification:** Complete interactive `ROLE_SMS`, `ROLE_CALL_SCREENING`, OEM notification listener, and reboot-recovery checks across Emulator and Pixel/Samsung/Oppo/Vivo devices.
3. **Maintainer Release Signing & Licensing:** Sign release artifacts with the maintainer keystore and add a root `LICENSE` file if distributing publicly.
