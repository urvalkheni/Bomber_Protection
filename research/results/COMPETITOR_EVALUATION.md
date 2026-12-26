# Competitor Evaluation & Gap Closure Report

## 1. Evidence Boundaries
- **Source-level inspection:** All 7 competitor repositories cloned into `/tmp/hunt_artifacts/repos/` (`SpamBlocker`, `SpamBlocker-Extended`, `RemoveSpammers`, `anti-sms-bomb`, `SMS-Bomb-Shield`, `AntiBomber`, `OpenShield`).
- **Shipped APK signature inspection:** 6 release APKs verified with REA `inspect_apk_signature` (see `docs/research/competitors/README.md`). Signature self-consistency does not prove source-to-APK correspondence.
- **Quantitative comparison:** `Bomber_Protection` measured via pure-JVM `BenchmarkReplayCli` on 6 synthetic scenarios (`145` events); `anti-sms-bomb` (`BALANCED`) and `SMS-Bomb-Shield` (`FloodDetector`) evaluated via **algorithmic models derived from source inspection** (`benchmarks/runners/competitor_eval.py`), not live Android APK execution. `OpenShield` (passive `SMS_RECEIVED` observer) and `AntiBomber` (static allowlist/blocklist) are not directly comparable on burst-rate scenarios due to architectural differences.

## 2. Quantitative Comparison (`benchmarks/scenarios/*.tsv`, 145 Events)

| System | Verification Type | Precision | Recall | F1 | FPR | Notes |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **`Bomber_Protection`** | Measured JVM `shield-core` replay | **1.0000** | 0.8462 | 0.9167 | **0.0000** | Zero false positives; preserved 2/2 critical smokescreen alerts |
| `anti-sms-bomb` (`BALANCED`) | Source-inspected algorithmic model | 0.9753 | **0.8681** | **0.9186** | 0.0370 | 2 false positives on critical alerts during flood (`05_fraud_smokescreen`) |
| `SMS-Bomb-Shield` (`FloodDetector`) | Source-inspected algorithmic model | 0.9833 | 0.6484 | 0.7815 | 0.0185 | Misses first 9 flood messages before 10-msg threshold; 30-min sticky window |

## 3. Gap Closure Status (Phases 01–15)

| Gap from `docs/research/competitors/` | Origin | Status in `Bomber_Protection` |
| :--- | :--- | :--- |
| Fraud-smokescreen alert | `SMS-Bomb-Shield` (Apache-2.0) | **Closed** (Phase 08: `CriticalMessageDetector` + `FraudAlertNotifier`) |
| Call-bombing screening | `SMS-Bomb-Shield` / `SpamBlocker` | **Closed** (Phase 09: `ShieldCallScreeningService` + `CallScreeningPolicy`) |
| NFKC + zero-width + digit folding + DLT suffix | `anti-sms-bomb` (GPL-3.0) | **Closed** (Phase 06: `MessageNormalizer` + `SenderNormalizer`) |
| Android 15+ redacted notification fallback | `anti-sms-bomb` (GPL-3.0) | **Closed** (Phase 13: `CompanionProtectionPolicy`) |
| Lockscreen auxiliary signal | `SpamBlocker` (MIT) | **Closed** (Phase 10: `KeyguardManager.isKeyguardLocked()`) |
| Zero-network CI `aapt2` verification gate | `RemoveSpammers` (MIT) | **Closed** (Phase 01: `verify_permissions.sh`) |
| CSV formula neutralization + 1909/1930 | `SMS-Bomb-Shield` (Apache-2.0) | **Closed** (Phases 08 & 11: `SensitiveDataRedactor`, `ReportingHelper`) |
| Functional compose/inbox + Quick Settings tile | `AntiBomber` (GPL-3.0) | **Closed** (Phase 14: `ComposeSmsActivity`, `InboxActivity`, `ShieldTileService`) |

## 4. Intentionally Rejected Features
- **Camera torch flashing on allowed notifications** (`SpamBlocker-Extended`): Unnecessary hardware/permission (`CAMERA`, `FLASHLIGHT`) footprint for an SMS shield.
- **`TelecomManager.endCall()` reflection/Truecaller bypass** (`SMS-Bomb-Shield`): Fragile across OEMs; `RoleManager.ROLE_CALL_SCREENING` is the sanctioned Android API.
- **Passive `SMS_RECEIVED`-only architecture** (`OpenShield`): Cannot suppress inbox delivery on modern Android.

## 5. License Compliance
All new code in `Bomber_Protection` was written from scratch in Java 17/XML using architectural insights only—no GPL-3.0 source code was copied from `anti-sms-bomb`, `AntiBomber`, or `OpenShield`.
