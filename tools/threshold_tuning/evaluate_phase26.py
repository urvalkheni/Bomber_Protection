#!/usr/bin/env python3
"""Phase 26 Detection Evaluation: tuning vs held-out splits, Wilson 95% CIs, campaign metrics, and ablation."""

import glob
import json
import math
import os
import statistics
import subprocess
import sys

CLASSPATH = "shield-core/build/classes/java/main"
MAIN_CLASS = "com.smsshield.core.bench.BenchmarkReplayCli"
MODES = [
    "adaptive",
    "static",
    "ablate_no_campaign_lock",
    "ablate_no_near_template",
    "ablate_no_cluster_thresholds",
]


def wilson_ci(successes, total, z=1.96):
    if total == 0:
        return [0.0, 1.0]
    p = successes / total
    denom = 1.0 + (z * z) / total
    center = (p + (z * z) / (2.0 * total)) / denom
    half = (z * math.sqrt((p * (1.0 - p) + (z * z) / (4.0 * total)) / total)) / denom
    return [round(max(0.0, center - half), 4), round(min(1.0, center + half), 4)]


def percentile(sorted_vals, pct):
    if not sorted_vals:
        return 0.0
    idx = min(len(sorted_vals) - 1, int((pct / 100.0) * len(sorted_vals)))
    return sorted_vals[idx]


def evaluate_split(scenario_paths, mode):
    tp = fp = tn = fn = 0
    fn_warmup_primary = 0
    fn_established_missed = 0
    critical_total = critical_preserved = 0
    campaigns_total = 0
    campaigns_detected = 0
    campaign_warmup_events = []
    campaign_warmup_ms = []
    latencies_ns = []

    for path in scenario_paths:
        with open(path, encoding="utf-8") as f:
            input_rows = [
                l.rstrip("\n") for l in f
                if l.strip() and not l.startswith("#") and not l.startswith("timestamp_ms\t")
            ]

        proc = subprocess.run(
            ["java", "-cp", CLASSPATH, MAIN_CLASS, path, mode],
            capture_output=True,
            text=True,
            check=True,
        )
        lines = proc.stdout.strip().splitlines()
        has_campaign = any(r.split("\t")[4].strip() == "SUPPRESS" for r in input_rows)
        first_suppress_ts = None
        first_detected_idx = None
        suppress_seen = 0

        if has_campaign:
            campaigns_total += 1

        for raw_row, out_line in zip(input_rows, lines):
            ts_str = raw_row.split("\t")[0]
            ts_ms = int(ts_str)
            expected, action, reason, escalation, critical_alert, lat_str = out_line.split("\t")
            latencies_ns.append(int(lat_str))
            suppressed = action != "ALLOW"

            if expected == "SUPPRESS":
                suppress_seen += 1
                if first_suppress_ts is None:
                    first_suppress_ts = ts_ms
                if suppressed:
                    tp += 1
                    if first_detected_idx is None:
                        first_detected_idx = suppress_seen
                        campaigns_detected += 1
                        campaign_warmup_events.append(suppress_seen - 1)
                        campaign_warmup_ms.append(ts_ms - first_suppress_ts)
                else:
                    fn += 1
                    if reason == "otp_primary_selected":
                        fn_warmup_primary += 1
                    else:
                        fn_established_missed += 1
            elif expected == "ALLOW_CRITICAL":
                critical_total += 1
                if not suppressed and critical_alert == "true":
                    critical_preserved += 1
                    tn += 1
                else:
                    fp += 1
            else:
                if suppressed:
                    fp += 1
                else:
                    tn += 1

    precision = tp / (tp + fp) if (tp + fp) else 1.0
    recall = tp / (tp + fn) if (tp + fn) else 1.0
    f1 = (2 * precision * recall / (precision + recall)) if (precision + recall) else 0.0
    fpr = fp / (fp + tn) if (fp + tn) else 0.0
    lat_ms = sorted(x / 1_000_000.0 for x in latencies_ns)

    return {
        "mode": mode,
        "events": tp + fp + tn + fn,
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "fn_warmup_primary": fn_warmup_primary,
        "fn_established_missed": fn_established_missed,
        "precision": round(precision, 4),
        "precision_ci95": wilson_ci(tp, tp + fp),
        "recall": round(recall, 4),
        "recall_ci95": wilson_ci(tp, tp + fn),
        "f1": round(f1, 4),
        "fpr": round(fpr, 4),
        "fpr_ci95": wilson_ci(fp, fp + tn),
        "critical_preserved": critical_preserved,
        "critical_total": critical_total,
        "campaigns_detected": campaigns_detected,
        "campaigns_total": campaigns_total,
        "mean_warmup_events": round(statistics.mean(campaign_warmup_events), 2) if campaign_warmup_events else 0.0,
        "mean_warmup_ms": round(statistics.mean(campaign_warmup_ms), 1) if campaign_warmup_ms else 0.0,
        "p50_ms": round(percentile(lat_ms, 50), 4),
        "p95_ms": round(percentile(lat_ms, 95), 4),
        "p99_ms": round(percentile(lat_ms, 99), 4),
    }


def main():
    if not os.path.isdir(CLASSPATH):
        print("ERROR: shield-core classes not compiled.", file=sys.stderr)
        sys.exit(1)

    tuning = sorted(glob.glob("benchmarks/scenarios/*.tsv"))
    held_out = sorted(glob.glob("benchmarks/held_out/*.tsv"))

    results = {"tuning": {}, "held_out": {}}
    for mode in MODES:
        results["tuning"][mode] = evaluate_split(tuning, mode)
        results["held_out"][mode] = evaluate_split(held_out, mode)

    os.makedirs("benchmarks/reports", exist_ok=True)
    with open("benchmarks/reports/phase26_evaluation.json", "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2)

    for split_name in ("tuning", "held_out"):
        print(f"\n=== {split_name.upper()} ===")
        print("| Mode | Events | TP/FP/TN/FN | Warmup/Missed FN | Precision (95% CI) | Recall (95% CI) | F1 | Campaigns | Warmup (ev/ms) | Crit |")
        print("| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |")
        for mode in MODES:
            r = results[split_name][mode]
            print(
                f"| `{mode}` | {r['events']} | {r['tp']}/{r['fp']}/{r['tn']}/{r['fn']} | "
                f"{r['fn_warmup_primary']}/{r['fn_established_missed']} | "
                f"{r['precision']:.4f} {r['precision_ci95']} | {r['recall']:.4f} {r['recall_ci95']} | "
                f"{r['f1']:.4f} | {r['campaigns_detected']}/{r['campaigns_total']} | "
                f"{r['mean_warmup_events']}/{r['mean_warmup_ms']} | {r['critical_preserved']}/{r['critical_total']} |"
            )


if __name__ == "__main__":
    main()
