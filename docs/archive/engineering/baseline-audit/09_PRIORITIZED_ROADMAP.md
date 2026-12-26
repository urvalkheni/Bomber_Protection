# 09 — Prioritized Roadmap

Aligned with [Upgradation_Plan/plans.md](../Upgradation_Plan/plans.md) (Phases 00–19) and [Upgradation_Plan/things.md](../Upgradation_Plan/things.md):

- **P0 — Foundation & Reliability (Phases 00–05):**
  - Phase 00: Baseline audit (this phase).
  - Phase 01: Add Gradle Wrapper, CI build, dependency pinning, `aapt2` zero-network gate.
  - Phase 02: JVM unit tests, Room migration tests, Robolectric receiver tests.
  - Phase 03: Persist `ALLOW`ed SMS to `Telephony.Sms.Inbox`, standard notifications, scoped OEM notification suppression, `goAsync()` + bounded fail-open executor, non-destructive OTP handling.
  - Phase 04: Extract `shield-core` pure-Java module with independent analyzers & circuit breakers.
  - Phase 05: Persist `engine_state` and `recent_events` in Room for process-death/reboot recovery + monotonic `elapsedRealtime()` timing.
- **P1 — Core Protection & Hardening (Phases 06–09, 12–13):**
  - Phase 06: NFKC, zero-width strip, non-ASCII digit folding, DLT `-[STPG]` stripping.
  - Phase 07: Bounded auto-trust (prevent poisoning), refined `Expect OTP` & primary selection.
  - Phase 08: Fraud-smokescreen detector & high-priority alert.
  - Phase 09: `CallScreeningService` call-bombing protection.
  - Phase 12: Fix `backup_rules.xml` (`shield.db` + `shield_settings.xml`), CSV formula-injection neutralization, log redaction, DPDP erasure control.
  - Phase 13: Android 8–16 compatibility, Android 15 redacted-notification fallback, HyperOS/OneUI hardening, Companion Mode option.
- **P2/P3 — Intelligence, UX, Research & Release (Phases 10–11, 14–19):**
  - Adaptive baselines, campaign grouping UI, Quick Settings tile, Python simulation & benchmarks, competitor evaluation, optional experimental ML, final audit & release.
