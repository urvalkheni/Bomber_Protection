# Experimental Machine Learning Report (Phase 17)

## 1. Research Hypothesis
Can lightweight supervised/unsupervised ML models trained on privacy-preserving window features (no raw SMS text stored) outperform the deterministic+adaptive `shield-core` engine on held-out synthetic scenarios without increasing false positives on legitimate OTPs and critical financial alerts?

## 2. Experimental Setup (Leak-Free Split)
- **Features (8 privacy-preserving numeric signals):** `count_60s`, `count_120s`, `unique_senders_120s`, `entropy_ratio`, `template_reuse_120s`, `has_otp_token`, `has_domain`, `is_enterprise_dlt`.
- **Training Set (`seed=101`):** Disjoint synthetic campaigns (`80` calm + `60` flood events). `IsolationForest` trained exclusively on calm (`ALLOW`) events.
- **Held-Out Evaluation Set (`seed=42`):** Exact `benchmarks/scenarios/*.tsv` (`145` events) used in Phases 15–16.

## 3. Measured Results

| System / Model | Precision | Recall | F1 | FPR | False Positives (of 54) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **`shield-core` (Deterministic + Adaptive)** | **1.0000** | 0.8462 | 0.9167 | **0.0000** | **0** |
| `LogisticRegression` | 0.9667 | 0.9560 | 0.9613 | 0.0556 | 3 |
| `DecisionTree (depth=4)` | 0.9579 | **1.0000** | **0.9785** | 0.0741 | 4 |
| `RandomForest (20, depth=5)` | 0.9677 | 0.9890 | 0.9783 | 0.0556 | 3 |
| `IsolationForest (unsupervised)` | 0.9381 | **1.0000** | 0.9681 | 0.1111 | 6 |

## 4. Deployment Cost & Recommendation
- **Recommendation: REJECT on-device ML / LiteRT deployment for V3/V4; CONTINUE offline research.**
- **Why:**
  1. All 4 ML models exhibited **5.56%–11.11% false-positive rates** (`3–6` false positives on `54` legitimate/critical events), failing the safety requirement of zero critical-message loss.
  2. `shield-core` achieved **0.00% FPR** at `0.58 ms` P50 latency with zero extra APK size (`LiteRT` would add native `.so` weight and JNI complexity).
  3. Revisit ML only after assembling a large (`10,000+` labeled samples) multilingual corpus (e.g., the arXiv 2022 153K scam dataset) for offline evaluation.
