#!/usr/bin/env python3
"""Isolated offline ML experiment (Phase 17) comparing lightweight classifiers
against deterministic+adaptive shield-core on held-out synthetic scenarios.

Never modifies production Android or shield-core code.
"""

import glob
import json
import os
import random
import re
import time

import numpy as np
from sklearn.ensemble import IsolationForest, RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.tree import DecisionTreeClassifier

OTP_RE = re.compile(r"\b\d{4,8}\b")
DOMAIN_RE = re.compile(r"\b(?:https?://)?(?:[a-z0-9-]+\.)+[a-z]{2,}\b", re.I)
DLT_RE = re.compile(r"^[A-Z]{2}-[A-Z0-9]+(?:-[STPG])?$", re.I)


def extract_features_from_rows(rows):
    """Computes privacy-preserving window features without retaining raw text."""
    w60 = []
    w120 = []
    senders120 = []
    templates120 = []
    X = []
    y = []

    for ts, sender, body, label in rows:
        w60 = [t for t in w60 if ts - t <= 60_000]
        w120 = [t for t in w120 if ts - t <= 120_000]
        senders120 = [(t, s) for t, s in senders120 if ts - t <= 120_000]
        templates120 = [(t, tmpl) for t, tmpl in templates120 if ts - t <= 120_000]

        tmpl = re.sub(r"\s+", " ", re.sub(r"\d", "", body.lower())).strip()
        w60.append(ts)
        w120.append(ts)
        senders120.append((ts, sender))
        templates120.append((ts, tmpl))

        c60 = len(w60)
        c120 = len(w120)
        uniq_s = len({s for _, s in senders120})
        ent_ratio = uniq_s / c120 if c120 else 0.0
        tmpl_reuse = sum(1 for _, t in templates120 if t == tmpl)
        has_otp = 1.0 if OTP_RE.search(body) else 0.0
        has_dom = 1.0 if DOMAIN_RE.search(body) else 0.0
        is_dlt = 1.0 if DLT_RE.match(sender.strip()) else 0.0

        X.append([c60, c120, uniq_s, ent_ratio, tmpl_reuse, has_otp, has_dom, is_dlt])
        y.append(1 if label == "SUPPRESS" else 0)

    return np.array(X, dtype=np.float64), np.array(y, dtype=np.int32)


def generate_training_campaigns(seed=101):
    """Generates separate training campaigns (disjoint from seed=42 eval set)."""
    rng = random.Random(seed)
    rows = []
    ts = 1_600_000_000_000

    # Calm normal traffic
    for i in range(80):
        ts += rng.randint(150_000, 700_000)
        sender = f"+1555099{i%7:04d}" if i % 3 else "VM-BANK99-S"
        body = f"{1000+i} is your code at bank99.example" if i % 3 == 0 else f"Dinner at {i%12+1}?"
        rows.append((ts, sender, body, "ALLOW"))

    # Separate synthetic DLT flood campaign
    ts += 1_000_000
    for i in range(60):
        ts += rng.randint(600, 1_600)
        sender = f"{['VM','JK','BZ','AD'][i%4]}-TRN{i:02d}-S"
        body = f"{2000+i} is your login verification OTP"
        rows.append((ts, sender, body, "ALLOW" if i == 0 else "SUPPRESS"))

    return rows


def load_held_out_eval():
    X_all, y_all = [], []
    for path in sorted(glob.glob("benchmarks/scenarios/*.tsv")):
        rows = []
        with open(path, "r", encoding="utf-8") as f:
            f.readline()
            for line in f:
                cols = line.rstrip("\n").split("\t")
                if len(cols) == 5:
                    rows.append((int(cols[0]), cols[1], cols[3], cols[4]))
        X_s, y_s = extract_features_from_rows(rows)
        X_all.append(X_s)
        y_all.append(y_s)
    return np.vstack(X_all), np.concatenate(y_all)


def eval_preds(name, y_true, y_pred, elapsed_ms):
    tp = int(np.sum((y_true == 1) & (y_pred == 1)))
    fp = int(np.sum((y_true == 0) & (y_pred == 1)))
    tn = int(np.sum((y_true == 0) & (y_pred == 0)))
    fn = int(np.sum((y_true == 1) & (y_pred == 0)))
    prec = tp / (tp + fp) if (tp + fp) else 1.0
    rec = tp / (tp + fn) if (tp + fn) else 1.0
    f1 = (2 * prec * rec / (prec + rec)) if (prec + rec) else 0.0
    fpr = fp / (fp + tn) if (fp + tn) else 0.0
    return {
        "model": name,
        "tp": tp, "fp": fp, "tn": tn, "fn": fn,
        "precision": round(prec, 4),
        "recall": round(rec, 4),
        "f1": round(f1, 4),
        "fpr": round(fpr, 4),
        "eval_ms_per_event": round(elapsed_ms / len(y_true), 4),
    }


def main():
    train_rows = generate_training_campaigns(seed=101)
    X_train, y_train = extract_features_from_rows(train_rows)
    X_test, y_test = load_held_out_eval()

    models = [
        ("LogisticRegression", LogisticRegression(max_iter=500, random_state=42)),
        ("DecisionTree(depth=4)", DecisionTreeClassifier(max_depth=4, random_state=42)),
        ("RandomForest(20,depth=5)", RandomForestClassifier(n_estimators=20, max_depth=5, random_state=42)),
    ]

    results = []
    for name, clf in models:
        clf.fit(X_train, y_train)
        t0 = time.perf_counter()
        preds = clf.predict(X_test)
        elapsed_ms = (time.perf_counter() - t0) * 1000.0
        results.append(eval_preds(name, y_test, preds, elapsed_ms))

    # Unsupervised IsolationForest trained only on calm ALLOW samples
    X_calm = X_train[y_train == 0]
    iso = IsolationForest(contamination=0.02, random_state=42)
    iso.fit(X_calm)
    t0 = time.perf_counter()
    iso_raw = iso.predict(X_test)
    elapsed_ms = (time.perf_counter() - t0) * 1000.0
    iso_preds = np.where(iso_raw == -1, 1, 0)
    results.append(eval_preds("IsolationForest(unsupervised)", y_test, iso_preds, elapsed_ms))

    os.makedirs("research/results", exist_ok=True)
    with open("research/results/ml_experiment_results.json", "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2)
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
