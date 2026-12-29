# 10 — Implementation Branch Plan

Following [Upgradation_Plan/things.md](../Upgradation_Plan/things.md) §14 and [Upgradation_Plan/plans.md](../Upgradation_Plan/plans.md):

| Phase | Branch Name | Scope |
| :---: | :--- | :--- |
| 00 | `audit/baseline-verification` | Read-only repository audit & `Audit/` deliverables |
| 01 | `chore/build-foundation` | Gradle wrapper, CI workflow, zero-network permission check |
| 02 | `test/shield-engine-baseline` | JVM unit tests, Room migration tests, Robolectric tests |
| 03 | `fix/sms-delivery-reliability` | `ALLOW` inbox write, notifications, scoped listener, `goAsync()` |
| 04 | `refactor/shield-core` | Extract pure-Java `shield-core` module + analyzer interfaces |
| 05 | `feat/persistent-engine-state` | Room `engine_state` & `recent_events`, process-death recovery |
| 06 | `feat/message-normalization` | NFKC, zero-width strip, digit folding, DLT suffix strip |
| 07 | `feat/otp-trust-intelligence` | Anti-poisoning trust, non-destructive OTP grouping |
| 08 | `feat/fraud-smokescreen-defense` | Sensitive financial/SIM-swap detector + alert |
| 09 | `feat/call-bombing-defense` | `CallScreeningService` integration |
| 10 | `feat/adaptive-detection` | Interarrival, EMA baseline, hysteresis |
| 11 | `feat/campaign-intelligence` | Incident grouping, attack timeline, forensics |
| 12 | `security/privacy-hardening` | Backup exclusion, CSV sanitization, log redaction, data wipe |
| 13 | `compat/android-oem-hardening` | API 26–36, Android 15 redaction, OEM compatibility |
| 14 | `feat/messaging-ux` | Dashboard, campaign/quarantine UX, Quick Settings tile |
| 15 | `research/simulation-benchmarks` | Python synthetic dataset & benchmark runner |
| 16 | `research/competitor-evaluation` | Standardized 8-app comparative benchmark |
| 17 | `research/experimental-ml` | Offline ML evaluation (gated by dataset size) |
| 18 | `audit/final-integration-security` | End-to-end security, soak, and regression audit |
| 19 | `release/v3.0` | Signed release artifacts, docs, changelog |
