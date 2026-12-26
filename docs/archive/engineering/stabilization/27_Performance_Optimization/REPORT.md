# Phase 27 — Performance Profiling, Latency & Memory Optimization

The branch `stabilization/phase-27-performance-optimization` starts from Phase 26 (`42f5994`).

## Bottlenecks Identified & Optimized

| Component | Bottleneck | Optimization |
| --- | --- | --- |
| `BurstDetector` | `unknownSenderBuckets` used an unbounded `HashMap`, allowing unbounded heap growth under rotating-sender floods. `cleanupQueueMap` allocated an `ArrayList<String>` twice per SMS. | Replaced `unknownSenderBuckets` with an LRU-bounded `LinkedHashMap` (`MAX_UNKNOWN_BUCKETS = 256`). Replaced `ArrayList` allocations in `cleanupQueueMap` with in-place `Iterator.remove()`. |
| `TemplateHasher` & `TemplateAnalyzer` | `nearTemplateCount` called `String.split("\\s+")` and allocated two `HashSet`s per stored sample (up to 50 samples = 100 regex splits/allocations per SMS). `trimMaps` allocated two `ArrayList<String>`s per SMS. | Added `TemplateHasher.tokenize(...)` and `jaccardSimilarity(Set<String>, Set<String>)`, precomputed `CanonicalSample.tokens` once on insert, and replaced `trimMaps` `ArrayList` allocations with `Iterator.remove()`. |
| Regression coverage | No automated check verified `unknownSenderBuckets` upper bound. | Added `PropertyAndPerformanceRegressionTest#burstDetectorAndTemplateAnalyzer_keepCachesBoundedAndAccurate`. |

## Before vs After Measurements (Pure-JVM `shield-core` Replay)

| Split | Metric | Before | After | Detection Parity |
| --- | --- | :---: | :---: | --- |
| Tuning (145 events) | P50 / P95 / P99 (ms) | `0.5510` / `1.8103` / `39.8600` | `0.5548` / `2.1055` / `37.0653` | `77/0/54/14` (exact match across all 5 modes) |
| Held-Out (45 events) | P50 / P95 / P99 (ms) | `0.9452` / `39.2119` / `40.9099` | `0.7788` / `36.0419` / `37.5603` | `20/0/18/7` (exact match across all 5 modes) |

## Verification
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:classes :shield-core:test --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `python3 tools/threshold_tuning/evaluate_phase26.py`: **PASSED** (exact detection parity across all 5 modes on both splits).

## Limits
Android receiver/Room/UI/battery profiling requires Android SDK `platforms/android-34` and on-device benchmarking, which remain blocked locally because `ANDROID_HOME` / `platforms/android-34` is not installed on this machine.
