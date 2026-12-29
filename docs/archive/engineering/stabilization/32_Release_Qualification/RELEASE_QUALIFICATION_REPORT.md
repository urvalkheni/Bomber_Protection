# Phase 32 — Final Production Release Qualification Report

**Release Gate Verdict:** **NOT RELEASE READY** (Local Android SDK `platforms/android-34` & Emulator Gate Blocked)
**Candidate Version:** `3.0.0-rc1` (`versionName "3.0.0"`, `versionCode 3` — do **not** tag/publish stable `v3.0.0` until CI/SDK-34 Android gates and multi-device qualification pass)
**Branch:** `stabilization/phase-32-release-qualification` (off Phase 31 `27ec75d`)

---

## 1. Release Gate Summary

| Gate | Status | Evidence / Blocker |
| --- | :---: | --- |
| `:shield-core:test` (JVM unit, property, performance) | **PASS** | `BUILD SUCCESSFUL` (Java 17) |
| `:shield-core:jacocoTestReport` | **PASS** | `85.7%` lines (`1203/1404`), `70.2%` branches (`653/930`) |
| Offline detection benchmark & 5-mode ablation | **PASS** | Tuning F1 `0.9167` (`0` FP, `14/14` warmup FN); Held-out F1 `0.8511` (`0` FP, `7/7` warmup FN) |
| `:app:testDebugUnitTest` (Robolectric & Room) | **FAIL / BLOCKED** | Missing `ANDROID_HOME` / `platforms/android-34` on host |
| `:app:lintDebug` | **FAIL / BLOCKED** | Missing `ANDROID_HOME` / `platforms/android-34` on host |
| `:app:assembleDebug` & `:app:assembleRelease` | **FAIL / BLOCKED** | Missing `ANDROID_HOME` / `platforms/android-34` on host |
| Android Emulator (`E4`) | **FAIL / BLOCKED** | `emulator`, `sdkmanager`, `avdmanager` not installed on host |
| Physical Device (`E5` partial — Xiaomi `23122PCD1I`, Android 16) | **PARTIAL PASS** | Pre-Phase-24 `v3.0.0` APK verified zero `INTERNET`, clean launch (`WaitTime=1151ms`), `RequestRoleActivity`, 0 `AndroidRuntime:E` crashes; Phase 23 `QuarantineKeystoreDeviceTest` (3/3) passed |
| OWASP MASVS / MASTG Security Audit (Phase 30) | **PASS** | 0 Critical/High findings; `F-001`–`F-018` resolved |

---

## 2. Verified Feature Matrix (E0–E5)

| Feature | Evidence Level | Notes |
| --- | :---: | --- |
| Core detection, normalization, trust & anti-poisoning (`shield-core`) | `E3` | Pure-JVM unit, property, throughput, and replay tests pass |
| Quarantine AES-256-GCM Keystore encryption, Room 7→8 migration, local erase | `E3*` / `E5` | Passed in Phase 23 Robolectric + Android 16 instrumentation (`QuarantineKeystoreDeviceTest`) |
| Off-main-thread queue-overflow fail-open & SIM/timestamp dedup (Phase 24) | `E1` / `E3*` | Source & Robolectric tests updated; local `:app` execution blocked by missing SDK 34 |
| Default SMS role (`ROLE_SMS`), `SmsSender`, `InboxActivity`, `ConversationActivity` | `E1` / `E5` partial | SMS-only scope disclosed; MMS & RCS unsupported under zero-`INTERNET` |
| Call screening (`ShieldCallScreeningService`), Companion notification mode, Quick Tile | `E1` / `E3` (policy) | Policy unit-tested on JVM; live Android runtime unverified (`E4/E5 pending`) |

---

## 3. Artifacts, Checksums & SBOM

- **SBOM:** `Stabilization/32_Release_Qualification/SBOM.json` (CycloneDX 1.5 dependency inventory from `gradle/libs.versions.toml`).
- **SHA-256 Checksums (verified on host):**
  - `shield-core/build/libs/shield-core.jar`: `8fe50ee9c5918b233bcf2d884342fb3fd5eba5a815b1befc10f3e3e269c30ef5`
  - `app/build/outputs/apk/debug/app-debug.apk` *(pre-Phase-24 Dec 24 build)*: `6d7a34a3cdb39156b0324647bc83ed47658ec8f02f5a14a91858c55e2b0ea489`

---

## 4. Known Limitations

1. **SMS-Only Full Protection:** MMS downloading/filtering and RCS chats are not supported under the zero-`INTERNET` privacy guarantee.
2. **Outgoing SMS:** Single-SIM default `SmsManager` without `sentIntent`/`deliveryIntent` carrier status tracking.
3. **Unverified Environments:** Fresh Phase 24–32 APK build, Android Emulator (`E4`), and Pixel/Samsung/Oppo/Vivo devices remain unverified until CI/SDK-34 execution.

---

## 5. Release Notes Draft (`3.0.0-rc1`)

- Hardened `SmsReceiver` queue-overflow fail-open off the main thread and tightened `SmsInboxWriter` deduplication by `(sender, body, subId, timestampMs)`.
- Added deterministic property-based & 2,000-event throughput tests, `:shield-core` JaCoCo coverage (`85.7%` lines), leak-free held-out detection evaluation + 5-mode ablation, and bounded `BurstDetector` / precomputed `TemplateAnalyzer` optimizations.
- Disclosed Full Protection as SMS-only (with MMS/RCS limitations), completed OWASP MASVS/MASTG audit (`0` Critical/High), and reconciled `CURRENT_SYSTEM_REPORT.md` & `README.md`.

---

## 6. Rollback Procedure

1. Do **not** merge `stabilization/*` branches or tag `v3.0.0` until CI (`.github/workflows/android-ci.yml`) passes `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`.
2. If a regression is found after merging any stabilization PR, revert the merge commit on `main` (`git revert -m 1 <merge-sha>`) rather than force-pushing.
3. For users downgrading or uninstalling on-device: Room schema v8 is forward-compatible from v6/v7; local app erasure (`PrivacyPolicyManager.wipeAllUserData`) deletes `shield.db*` and retires the Android Keystore key cleanly without touching `Telephony.Sms.Inbox`.
