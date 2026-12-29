# Phase 17 Report — Experimental Machine Learning

- **Phase:** `17 — Experimental Machine Learning`
- **Branch:** `research/experimental-ml`
- **Starting Commit:** `70a517d` (`research/competitor-evaluation`)

## 1. Changes Implemented
- Added isolated offline Python experiment `research/experiments/ml_baseline_experiment.py` (using `numpy 2.3.5` and `scikit-learn 1.9.0`; zero changes to `app/` or `shield-core/`).
- Evaluated `LogisticRegression`, `DecisionTree(depth=4)`, `RandomForest(20, depth=5)`, and `IsolationForest` on `seed=101` training campaigns against the held-out `seed=42` `benchmarks/scenarios/*.tsv` (`145` events).
- Recorded results in `research/results/ml_experiment_results.json` and `research/results/ML_EXPERIMENT_REPORT.md`.

## 2. Actual Measured Results & Recommendation
- **All 4 ML models had `5.56%–11.11%` FPR** (`3–6` false positives on `54` non-suppress events), whereas `shield-core` achieved **`0.00%` FPR** (`0` false positives) at `0.58 ms` P50 latency.
- **Decision:** Reject on-device ML / LiteRT for production; keep deterministic+adaptive `shield-core` and continue offline ML research only when larger labeled corpora are available.

## 3. Commit Status
- Committed on branch `research/experimental-ml` (not merged into `main`).
