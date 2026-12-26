# Research & Competitive Analysis (`docs/research/`)

This directory contains **reference documentation** and **competitive landscape notes** for `Bomber_Protection` (`SMS Shield`).

## Directory Structure

- **`docs/research/` (Technical Reference Documentation):**
  - [open_source_landscape.md](open_source_landscape.md) — Survey of open-source SMS defense, rate-limiting, and telecom projects.
  - [server_side_defense_and_production.md](server_side_defense_and_production.md) — Server-side OTP endpoint protection patterns.
  - [sms_protocol_deep_dive.md](sms_protocol_deep_dive.md) — SS7/MAP, SMPP, LTE/5G SMS signaling and 140-byte constraints.
  - [research_papers_and_datasets.md](research_papers_and_datasets.md) — Academic literature and dataset references.
- **`docs/research/competitors/` (Competitive Research):**
  - `README.md`, `competitor_matrix.json`, `github_landscape_metadata.json`, `repo_deep_dives.md`, `extracted_patterns_and_rules.txt`, and `upgrade_blueprint_for_bomber_protection.md` — Comparative analysis of open-source SMS/call-filtering apps and extracted architectural/heuristic patterns.

## Relationship to `research/` and `benchmarks/`

- **Executable ML & dataset research** lives in [`research/`](../../research/datasets/DATASET_CARD.md) (e.g., `research/experiments/ml_baseline_experiment.py` and `research/results/ML_EXPERIMENT_REPORT.md`, which documents the negative ML baseline result).
- **Synthetic traffic fixtures, replay runners, and evaluation reports** live in [`benchmarks/`](../../benchmarks/BENCHMARK_METHODOLOGY.md) (`scenarios/`, `held_out/`, `runners/`, and `reports/`).
