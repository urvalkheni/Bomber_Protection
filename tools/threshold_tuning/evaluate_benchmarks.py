#!/usr/bin/env python3
"""Runs BenchmarkReplayCli against all synthetic scenarios for both adaptive and static modes."""

import glob
import json
import os
import statistics
import subprocess
import sys

CLASSPATH = "shield-core/build/classes/java/main"
MAIN_CLASS = "com.smsshield.core.bench.BenchmarkReplayCli"


def percentile(sorted_vals, pct):
    if not sorted_vals:
        return 0.0
    idx = min(len(sorted_vals) - 1, int((pct / 100.0) * len(sorted_vals)))
    return sorted_vals[idx]


def run_mode(scenario_paths, mode):
    tp = fp = tn = fn = 0
    critical_total = critical_preserved = 0
    latencies_ns = []
    per_scenario = {}

    for path in scenario_paths:
        proc = subprocess.run(
            ["java", "-cp", CLASSPATH, MAIN_CLASS, path, mode],
            capture_output=True,
            text=True,
            check=True,
        )
        s_tp = s_fp = s_tn = s_fn = s_crit_ok = s_crit_tot = 0
        for line in proc.stdout.strip().splitlines():
            expected, action, reason, escalation, critical_alert, lat_str = line.split("\t")
            lat_ns = int(lat_str)
            latencies_ns.append(lat_ns)
            suppressed = action != "ALLOW"

            if expected == "SUPPRESS":
                if suppressed:
                    tp += 1
                    s_tp += 1
                else:
                    fn += 1
                    s_fn += 1
            elif expected == "ALLOW_CRITICAL":
                critical_total += 1
                s_crit_tot += 1
                if not suppressed and critical_alert == "true":
                    critical_preserved += 1
                    s_crit_ok += 1
                    tn += 1
                    s_tn += 1
                else:
                    fp += 1
                    s_fp += 1
            else:  # ALLOW
                if suppressed:
                    fp += 1
                    s_fp += 1
                else:
                    tn += 1
                    s_tn += 1

        per_scenario[os.path.basename(path)] = {
            "tp": s_tp, "fp": s_fp, "tn": s_tn, "fn": s_fn,
            "critical_preserved": s_crit_ok, "critical_total": s_crit_tot,
        }

    precision = tp / (tp + fp) if (tp + fp) else 1.0
    recall = tp / (tp + fn) if (tp + fn) else 1.0
    f1 = (2 * precision * recall / (precision + recall)) if (precision + recall) else 0.0
    fpr = fp / (fp + tn) if (fp + tn) else 0.0
    lat_ms = sorted(x / 1_000_000.0 for x in latencies_ns)

    return {
        "mode": mode,
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "precision": round(precision, 4),
        "recall": round(recall, 4),
        "f1": round(f1, 4),
        "false_positive_rate": round(fpr, 4),
        "critical_preserved": critical_preserved,
        "critical_total": critical_total,
        "latency_ms": {
            "p50": round(percentile(lat_ms, 50), 4),
            "p95": round(percentile(lat_ms, 95), 4),
            "p99": round(percentile(lat_ms, 99), 4),
            "mean": round(statistics.mean(lat_ms), 4) if lat_ms else 0.0,
        },
        "scenarios": per_scenario,
    }


def main():
    if not os.path.isdir(CLASSPATH):
        print("ERROR: shield-core classes not compiled. Run ./gradlew :shield-core:classes", file=sys.stderr)
        sys.exit(1)

    scenarios = sorted(glob.glob("benchmarks/scenarios/*.tsv"))
    adaptive = run_mode(scenarios, "adaptive")
    static = run_mode(scenarios, "static")

    os.makedirs("benchmarks/reports", exist_ok=True)
    out = {"adaptive": adaptive, "static": static}
    with open("benchmarks/reports/benchmark_results.json", "w", encoding="utf-8") as f:
        json.dump(out, f, indent=2)

    md = [
        "# Benchmark Report (Pure-JVM `shield-core` Replay)",
        "",
        "| Mode | Precision | Recall | F1 | FPR | Critical Preserved | P50 (ms) | P95 (ms) | P99 (ms) |",
        "| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |",
    ]
    for res in (adaptive, static):
        lat = res["latency_ms"]
        md.append(
            f"| `{res['mode']}` | {res['precision']:.4f} | {res['recall']:.4f} | {res['f1']:.4f} | "
            f"{res['false_positive_rate']:.4f} | {res['critical_preserved']}/{res['critical_total']} | "
            f"{lat['p50']:.4f} | {lat['p95']:.4f} | {lat['p99']:.4f} |"
        )
    with open("benchmarks/reports/BENCHMARK_REPORT.md", "w", encoding="utf-8") as f:
        f.write("\n".join(md) + "\n")

    print("\n".join(md))


if __name__ == "__main__":
    main()
