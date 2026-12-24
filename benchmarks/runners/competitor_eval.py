#!/usr/bin/env python3
"""Algorithmic comparison on identical synthetic TSV scenarios.

Compares:
- Bomber_Protection (actual pure-JVM shield-core replay via BenchmarkReplayCli)
- Model of anti-sms-bomb BALANCED rule (source-inspected: 5 OTPs / 4 senders / 2 min)
- Model of SMS-Bomb-Shield FloodDetector (source-inspected: >=10 events / 5 min -> 30 min)

Note: Competitor rows are algorithmic models from source inspection, not live APK execution.
"""

import glob
import json
import os
import subprocess


def eval_anti_sms_bomb_model(rows):
    """BALANCED: 5 OTP-like messages across 4 senders in 120s -> HOLD."""
    window = []
    tp = fp = tn = fn = 0
    for ts, sender, body, expected in rows:
        window = [(t, s) for t, s in window if ts - t <= 120_000]
        window.append((ts, sender))
        unique_senders = len({s for _, s in window})
        suppressed = len(window) >= 5 and unique_senders >= 4
        if expected == "SUPPRESS":
            tp += int(suppressed)
            fn += int(not suppressed)
        else:
            fp += int(suppressed)
            tn += int(not suppressed)
    return metrics("anti-sms-bomb (source model: BALANCED)", tp, fp, tn, fn)


def eval_sms_bomb_shield_model(rows):
    """FloodDetector: >=10 events in 5 min -> 30 min Bomb Mode (bank allowlist excluded)."""
    window = []
    bomb_until = 0
    tp = fp = tn = fn = 0
    for ts, sender, body, expected in rows:
        window = [t for t in window if ts - t <= 300_000]
        is_bank = "HDFC" in sender or "BANK" in sender
        if not is_bank:
            window.append(ts)
            if len(window) >= 10:
                bomb_until = ts + 1_800_000
        suppressed = (ts < bomb_until) and not is_bank
        if expected == "SUPPRESS":
            tp += int(suppressed)
            fn += int(not suppressed)
        else:
            fp += int(suppressed)
            tn += int(not suppressed)
    return metrics("SMS-Bomb-Shield (source model: FloodDetector)", tp, fp, tn, fn)


def eval_bomber_protection(paths):
    tp = fp = tn = fn = 0
    for path in paths:
        proc = subprocess.run(
            ["java", "-cp", "shield-core/build/classes/java/main",
             "com.smsshield.core.bench.BenchmarkReplayCli", path, "adaptive"],
            capture_output=True, text=True, check=True
        )
        for line in proc.stdout.strip().splitlines():
            expected, action, *_ = line.split("\t")
            suppressed = action != "ALLOW"
            if expected == "SUPPRESS":
                tp += int(suppressed)
                fn += int(not suppressed)
            else:
                fp += int(suppressed)
                tn += int(not suppressed)
    return metrics("Bomber_Protection (measured JVM shield-core)", tp, fp, tn, fn)


def metrics(name, tp, fp, tn, fn):
    prec = tp / (tp + fp) if (tp + fp) else 1.0
    rec = tp / (tp + fn) if (tp + fn) else 1.0
    f1 = (2 * prec * rec / (prec + rec)) if (prec + rec) else 0.0
    fpr = fp / (fp + tn) if (fp + tn) else 0.0
    return {
        "system": name,
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "precision": round(prec, 4),
        "recall": round(rec, 4),
        "f1": round(f1, 4),
        "fpr": round(fpr, 4),
    }


def load_tsv(path):
    rows = []
    with open(path, "r", encoding="utf-8") as f:
        f.readline()
        for line in f:
            cols = line.rstrip("\n").split("\t")
            if len(cols) == 5:
                rows.append((int(cols[0]), cols[1], cols[3], cols[4]))
    return rows


def main():
    paths = sorted(glob.glob("benchmarks/scenarios/*.tsv"))
    bp = eval_bomber_protection(paths)

    # Run per-scenario for competitor models and sum
    for name, fn_eval in [
        ("anti-sms-bomb", eval_anti_sms_bomb_model),
        ("SMS-Bomb-Shield", eval_sms_bomb_shield_model),
    ]:
        pass

    agg_anti = {"tp": 0, "fp": 0, "tn": 0, "fn": 0}
    agg_shield = {"tp": 0, "fp": 0, "tn": 0, "fn": 0}
    for p in paths:
        rows = load_tsv(p)
        r1 = eval_anti_sms_bomb_model(rows)
        r2 = eval_sms_bomb_shield_model(rows)
        for k in ("tp", "fp", "tn", "fn"):
            agg_anti[k] += r1[k]
            agg_shield[k] += r2[k]

    results = [
        bp,
        metrics("anti-sms-bomb (source model: BALANCED)", **agg_anti),
        metrics("SMS-Bomb-Shield (source model: FloodDetector)", **agg_shield),
    ]
    os.makedirs("benchmarks/reports", exist_ok=True)
    with open("benchmarks/reports/competitor_comparison.json", "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2)
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
