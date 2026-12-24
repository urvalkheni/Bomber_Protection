# Roadmap

`Bomber_Protection` is evolving from a V2 prototype into a production-grade, offline-first mobile communication defense platform.

- **V2 (Current Baseline):** Heuristic rotating-sender detection, Room logging, quarantine/restore, `Expect OTP` intent window.
- **V3 (Reliability & Core Defense — Phases 01–09):**
  - Reproducible Gradle Wrapper + CI + unit/migration/Robolectric tests.
  - Reliable `ALLOW` SMS inbox persistence, scoped notification suppression, `goAsync()` bounded processing, and process-death state recovery.
  - Pure-Java `shield-core` module, Unicode/DLT normalization, fraud-smokescreen alerts, and `CallScreeningService` call-bombing defense.
- **V4 (Intelligence, Security & UX — Phases 10–14):**
  - Adaptive traffic baselines, campaign incident grouping, backup/encryption/CSV hardening, Android 8–16 & OEM compatibility, and Quick Settings tile.
- **V5 (Research Validation & Release — Phases 15–19):**
  - Python synthetic traffic simulator & benchmarks, 8-app comparative evaluation, optional ML research, final security audit, and signed `v3.0` release.
