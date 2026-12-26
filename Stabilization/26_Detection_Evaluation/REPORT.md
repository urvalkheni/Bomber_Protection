# Phase 26 — Detection Engine Benchmark, Ablation & Held-Out Evaluation

The branch `stabilization/phase-26-detection-evaluation` starts from Phase 25 (`afa5165`).

## 1. Baseline Benchmark Reproduction & FN Investigation

Reproduced the exact 145-event tuning benchmark (`benchmarks/scenarios/*.tsv`) via `python3 tools/threshold_tuning/evaluate_benchmarks.py`:
- **Adaptive & Static:** `TP=77`, `FP=0`, `TN=54`, `FN=14`, Precision `1.0000`, Recall `0.8462`, F1 `0.9167`, FPR `0.0000`, Critical Preserved `2/2`.
- **Every single one of the 14 false negatives** (`03_dlt_sender_rotation`: 4, `04_unicode_obfuscated_flood`: 4, `05_fraud_smokescreen`: 3, `06_mixed_recovery`: 3) returned `action=ALLOW`, `reason=otp_primary_selected` during the initial campaign warm-up window (first 3–4 messages). **0 established-campaign messages were missed.**

## 2. Held-Out Evaluation & Ablation Results

Added 4 leak-free held-out scenarios under `benchmarks/held_out/` (45 events: multilingual/dual-SIM normal traffic, reconnect + concurrent OTPs, financial alerts amidst a smokescreen flood, and a low-and-slow rotating campaign) plus ablation toggles in `DetectionConfig` and `BenchmarkReplayCli`, evaluated with `python3 tools/threshold_tuning/evaluate_phase26.py`:

| Split | Mode | Events | TP/FP/TN/FN | Warmup/Missed FN | Precision (95% Wilson CI) | Recall (95% Wilson CI) | F1 | Campaigns | Warmup (ev/ms) | Crit |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Tuning | `adaptive` | 145 | 77/0/54/14 | 14/0 | 1.0000 [0.9525, 1.0] | 0.8462 [0.7582, 0.9061] | 0.9167 | 4/4 | 3.5 / 3739.8 | 2/2 |
| Tuning | `static` | 145 | 77/0/54/14 | 14/0 | 1.0000 [0.9525, 1.0] | 0.8462 [0.7582, 0.9061] | 0.9167 | 4/4 | 3.5 / 3739.8 | 2/2 |
| Tuning | `ablate_no_campaign_lock` | 145 | 77/0/54/14 | 14/0 | 1.0000 [0.9525, 1.0] | 0.8462 [0.7582, 0.9061] | 0.9167 | 4/4 | 3.5 / 3739.8 | 2/2 |
| Tuning | `ablate_no_near_template` | 145 | 73/0/54/18 | 18/0 | 1.0000 [0.9500, 1.0] | 0.8022 [0.7089, 0.8711] | 0.8902 | 4/4 | 4.5 / 4802.5 | 2/2 |
| Tuning | `ablate_no_cluster_thresholds` | 145 | 75/0/54/16 | 16/0 | 1.0000 [0.9513, 1.0] | 0.8242 [0.7333, 0.8888] | 0.9036 | 4/4 | 4.0 / 4114.8 | 2/2 |
| Held-Out | `adaptive` | 45 | 20/0/18/7 | 7/0 | 1.0000 [0.8389, 1.0] | 0.7407 [0.5532, 0.8683] | 0.8511 | 2/2 | 3.5 / 6200.0 | 2/2 |
| Held-Out | `static` | 45 | 20/0/18/7 | 7/0 | 1.0000 [0.8389, 1.0] | 0.7407 [0.5532, 0.8683] | 0.8511 | 2/2 | 3.5 / 6200.0 | 2/2 |
| Held-Out | `ablate_no_near_template` | 45 | 18/0/18/9 | 9/0 | 1.0000 [0.8241, 1.0] | 0.6667 [0.4782, 0.8136] | 0.8000 | 2/2 | 4.5 / 7850.0 | 2/2 |

### Key Conclusions
- **Near-template Jaccard matching** reduces warm-up latency by 1.0 event (~1.06s tuning, ~1.65s held-out) and improves F1 on both splits (`0.9167` vs `0.8902` tuning; `0.8511` vs `0.8000` held-out).
- **Cluster thresholds** reduce warm-up latency by 0.5 events on the tuning split (`0.9167` vs `0.9036`).
- **Threshold stability:** No threshold tightening was applied because 100% of FNs (`14/14` tuning, `7/7` held-out) are intentional `otp_primary_selected` warm-up events while preserving `0` FP across all 72 benign/critical events (`4/4` critical alerts preserved).

## Verification
- `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :shield-core:classes :shield-core:test --no-daemon`: **PASSED** (`BUILD SUCCESSFUL`).
- `python3 tools/threshold_tuning/evaluate_benchmarks.py`: **PASSED** (145-event baseline reproduced).
- `python3 tools/threshold_tuning/evaluate_phase26.py`: **PASSED** (tuning + held-out + 5-mode ablation).

## Limits
All metrics are measured on synthetic offline replay datasets (`E3` JVM); real-world carrier/OEM precision and recall are not claimed without field telemetry.
