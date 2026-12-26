# Phase 07 Report — Intelligent OTP & Trust Management

- **Phase:** `07 — Intelligent OTP & Trust Management`
- **Branch:** `feat/otp-trust-intelligence`
- **Starting Commit:** `7388e80` (`feat/message-normalization`)

## 1. Confirmed Issues Addressed
- `F-016`: Unknown senders could previously earn permanent `learned_trusted_senders` status after just 3 `ALLOW`ed OTPs without spacing or abuse checks.
- Unrelated concurrent service OTPs with active `Expect OTP` could be blocked by `campaign_lock_global_otp_limit` during an unrelated flood.
- `OtpClassifier` could misclassify currency amounts (`Rs. 5000`, `INR 12000`) or masked card/account digits (`XX1234`, `6019****`) as OTP tokens.

## 2. Changes Implemented
- **Anti-Poisoning `TrustPolicy` (`shield-core/policy/TrustPolicy.java`):**
  - Requires `autoTrustAfterSuccessCount = 5` clean OTPs spaced at least `minAutoTrustSpacingMs = 300_000L` (5 minutes) apart, only under `NORMAL` / `SUSPICIOUS` escalation with `riskScore < suspiciousScore`.
  - Added `revokeIfAbusive(...)` to revoke `learned_trusted_senders` if a learned sender later participates in an `ATTACK`-level event.
  - Added `TrustTier` separation (`MANUAL_WHITELIST`, `CONTACT`, `LEARNED_TRUST`, `TEMPORARY_INTENT`, `KNOWN_SERVICE_HEURISTIC`, `UNTRUSTED`).
- **Concurrent OTP & Classifier Hardening:**
  - Updated `PrimaryOtpSelector` so `userRequestedOtp`, `trustedByWhitelist`, and `trustedByContact` are not blocked by another campaign's `campaign_lock_global_otp_limit`.
  - Updated `OtpClassifier` to support `<#>` SMS Retriever and `@domain #code` WebOTP while filtering currency prefixes (`Rs.`, `INR`, `₹`, `$`, etc.) and masked account numbers (`XX1234`, `6019****`).
- **Android Persistence & Feedback:**
  - Added `getSenderLastSuccessMs`, `setSenderLastSuccessMs`, `recordUserRestoreFeedback`, and `getUserRestoreFeedbackCount` in `SettingsStore.java` and wired into `ShieldEngine.java` and `AttackLogStore.restoreQuarantined()`.
- **Tests:** Added `OtpAndTrustPolicyTest.java` (4 tests) and updated `ShieldEngineCharacterizationTest.java` (`antiPoisoningF016Fixed_threeOtpsDoNotAutoTrustUnknownSender`).

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL` — all **18** pure-JVM tests passed across `CoreShieldEngineTest`, `PersistentStateRecoveryTest`, `NormalizationAndDetectionTest`, and `OtpAndTrustPolicyTest`).

## 4. Commit Status
- Committed on branch `feat/otp-trust-intelligence` (not merged into `main`).
