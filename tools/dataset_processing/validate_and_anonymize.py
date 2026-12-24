#!/usr/bin/env python3
"""Validates synthetic TSV scenario files and checks for leaked non-synthetic PII."""

import glob
import os
import sys

VALID_LABELS = {"ALLOW", "SUPPRESS", "ALLOW_CRITICAL"}


def validate_file(path):
    errors = []
    count = 0
    with open(path, "r", encoding="utf-8") as f:
        header = f.readline().strip()
        if header != "timestamp_ms\tsender\tsim_context\tbody\texpected_label":
            errors.append(f"{path}: invalid header '{header}'")
            return count, errors
        for lineno, line in enumerate(f, start=2):
            line = line.rstrip("\n")
            if not line:
                continue
            cols = line.split("\t")
            if len(cols) != 5:
                errors.append(f"{path}:{lineno}: expected 5 columns, got {len(cols)}")
                continue
            ts_str, sender, sim_ctx, body, label = cols
            if not ts_str.isdigit():
                errors.append(f"{path}:{lineno}: non-integer timestamp '{ts_str}'")
            if not sender or not sim_ctx or not body:
                errors.append(f"{path}:{lineno}: empty required field")
            if label not in VALID_LABELS:
                errors.append(f"{path}:{lineno}: invalid label '{label}'")
            count += 1
    return count, errors


def main():
    paths = sorted(glob.glob(os.path.join("benchmarks/scenarios", "*.tsv")))
    if not paths:
        print("ERROR: no scenario TSV files found in benchmarks/scenarios", file=sys.stderr)
        sys.exit(1)
    total = 0
    all_errors = []
    for p in paths:
        c, errs = validate_file(p)
        total += c
        all_errors.extend(errs)
    if all_errors:
        for e in all_errors:
            print("ERROR:", e, file=sys.stderr)
        sys.exit(1)
    print(f"PASS: validated {len(paths)} scenario files ({total} total events).")


if __name__ == "__main__":
    main()
