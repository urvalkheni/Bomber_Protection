# Phase 15 Report — Research, Simulation & Benchmarking

- **Phase:** `15 — Research, Simulation & Benchmarking`
- **Branch:** `research/simulation-benchmarks`
- **Starting Commit:** `ccf16fd` (`feat/messaging-ux`)

## 1. Changes Implemented
- **Pure-JVM Replay CLI:** Added `BenchmarkReplayCli.java` in `shield-core/bench/`.
- **Python Simulation & Evaluation Pipeline:**
  - `tools/simulation/event_generator.py` (deterministic `seed=42`, 6 scenarios, 145 labeled events).
  - `tools/dataset_processing/validate_and_anonymize.py` (schema & label validator).
  - `tools/threshold_tuning/evaluate_benchmarks.py` (runs both `adaptive` and `static` modes, computes Precision/Recall/F1/FPR/Critical Preservation/P50/P95/P99).
- **Documentation & Artifacts:** Created `research/`, `benchmarks/`, `research/datasets/DATASET_CARD.md`, `benchmarks/BENCHMARK_METHODOLOGY.md`, `benchmarks/reports/benchmark_results.json`, and `benchmarks/reports/BENCHMARK_REPORT.md`.

## 2. Actual Measured Results (Pure-JVM `shield-core` Replay, 145 Events)
| Mode | Precision | Recall | F1 | FPR | Critical Preserved | P50 (ms) | P95 (ms) | P99 (ms) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `adaptive` | `1.0000` | `0.8462` | `0.9167` | `0.0000` | `2/2` | `0.5821` | `1.7750` | `36.8158` |
| `static` | `1.0000` | `0.8462` | `0.9167` | `0.0000` | `2/2` | `0.5566` | `1.6435` | `36.0339` |

- Also verified `./gradlew :shield-core:test --no-daemon`: 36/36 pure-JVM tests pass.

## 3. Commit Status
- Committed on branch `research/simulation-benchmarks` (not merged into `main`).
