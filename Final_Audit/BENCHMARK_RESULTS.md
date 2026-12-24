# Benchmark Results Summary (Phase 18)

Executed live via `python3 tools/threshold_tuning/evaluate_benchmarks.py` against `6` validated synthetic scenarios (`145` events):

| Mode | Precision | Recall | F1 | FPR | Critical Preserved | P50 (ms) | P95 (ms) | P99 (ms) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `adaptive` | `1.0000` | `0.8462` | `0.9167` | `0.0000` | `2/2` | `0.5709` | `1.7020` | `35.9320` |
| `static` | `1.0000` | `0.8462` | `0.9167` | `0.0000` | `2/2` | `0.5389` | `1.6271` | `35.5750` |

- `python3 tools/dataset_processing/validate_and_anonymize.py`: **PASS** (`6` files, `145` events).
- All 4 experimental ML models (`Phase 17`) exhibited `5.56%–11.11%` FPR and were rejected for production deployment.
