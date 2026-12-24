# Phase 06 Report — Advanced Detection & Normalization

- **Phase:** `06 — Advanced Detection & Normalization`
- **Branch:** `feat/message-normalization`
- **Starting Commit:** `895a782` (`feat/persistent-engine-state`)

## 1. Confirmed Issues Addressed
- `F-012`: `messageHash` and `OtpClassifier` lacked NFKC normalization, zero-width stripping, and non-ASCII digit folding.
- `F-017`: `resolveServiceIdentity` did not strip Indian DLT `-[STPG]` category suffixes (`VM-MARUTI-S` vs `JD-MARUTI-T`).
- `TrustScorer` `entropyRatio > 0.70d` penalty lacked `totalEntropyEvents > 5` guard (causing false-positive `suspicious_quarantine` on the very first unknown-number message).
- `SenderNormalizer.resolveServiceIdentity` merged unrelated numeric senders (`"1234"` and `"5678"`) into `"numeric"`.

## 2. Changes Implemented
- **Unicode & Bounded Normalization ([MessageNormalizer.java](../../shield-core/src/main/java/com/smsshield/core/normalization/MessageNormalizer.java)):**
  - Enforces `MAX_ANALYSIS_CHARS = 1024`, applies `Normalizer.Form.NFKC`, strips invisible zero-width/directional characters (`\u200B-\u200F`, `\u202A-\u202E`, `\u2060-\u206F`, `\uFEFF`), and folds Unicode decimal digits to ASCII `0-9` without mutating original `SmsEvent.body`.
- **DLT & Collision-Safe Sender Normalization ([SenderNormalizer.java](../../shield-core/src/main/java/com/smsshield/core/normalization/SenderNormalizer.java)):**
  - Added `extractDltCoreId()` (`^(?:[A-Z]{2}-)?([A-Z0-9]{3,11})(?:-[STPG])?$`) and skipped `NUMERIC`/`UNKNOWN` cluster fallback so distinct numeric senders stay isolated.
- **Near-Template Similarity & Multi-Window Burst Metrics:**
  - Added `jaccardSimilarity()` in `TemplateHasher.java` and bounded `nearTemplateCount()` (`MAX_RECENT_CANONICAL_TEMPLATES = 50`, threshold `0.75d`) in `TemplateAnalyzer.java`.
  - Added 300s window, `minInterarrivalMs()`, and `burstAcceleration()` in `BurstDetector.java`.
  - Added `DetectionEvidence.java` and `DetectionConfig` version `"v3-norm-1"`.
  - Fixed `TrustScorer.java` `totalEntropyEvents > 5` guard.

## 3. Verification & Actual Results
- `./gradlew :shield-core:test --no-daemon`: **PASS** (`BUILD SUCCESSFUL in 6s` — all **14** pure-JVM tests passed across `CoreShieldEngineTest`, `PersistentStateRecoveryTest`, and `NormalizationAndDetectionTest`).

## 4. Commit Status
- Committed on branch `feat/message-normalization` (not merged into `main`).
