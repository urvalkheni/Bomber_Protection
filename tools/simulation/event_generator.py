#!/usr/bin/env python3
"""Deterministic synthetic SMS scenario generator for offline benchmarking.

All phone numbers, sender IDs, and OTP tokens are synthetic placeholders.
Never sends real SMS or contacts external endpoints.
"""

import argparse
import os
import random

BASE_TS = 1_700_000_000_000

SCENARIO_HEADER = "timestamp_ms\tsender\tsim_context\tbody\texpected_label\n"


def write_tsv(path, rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(SCENARIO_HEADER)
        for ts, sender, sim, body, label in rows:
            clean_body = body.replace("\t", " ").replace("\n", " ")
            f.write(f"{ts}\t{sender}\t{sim}\t{clean_body}\t{label}\n")


def generate_normal_daily(rng):
    rows = []
    ts = BASE_TS
    senders = ["+15550101001", "+15550101002", "VM-HDFCBK-S", "JD-AMAZON-S", "+15550101003"]
    bodies = [
        "Hey, are we still meeting at 5pm?",
        "Your parcel has been dispatched.",
        "4821 is your OTP for login at hdfc.com",
        "Your order #4412 is out for delivery at amazon.in",
        "Reached home safely, talk tomorrow.",
    ]
    for i in range(40):
        idx = i % len(senders)
        gap = rng.randint(180_000, 900_000)
        ts += gap
        rows.append((ts, senders[idx], "slot_0", bodies[idx], "ALLOW"))
    return rows


def generate_reconnect_burst(rng):
    rows = []
    ts = BASE_TS
    msgs = [
        ("+15550102001", "Reached home safely"),
        ("+15550102002", "Call me when free"),
        ("+15550102003", "Meeting moved to 4pm"),
    ]
    for sender, body in msgs:
        ts += rng.randint(500, 1_200)
        rows.append((ts, sender, "slot_0", body, "ALLOW"))
    return rows


def generate_dlt_sender_rotation(rng):
    rows = []
    ts = BASE_TS
    prefixes = ["VM", "JK", "BZ", "AD", "AX", "BP", "JD", "QP", "VK", "TM"]
    suffixes = ["S", "T", "P", "G"]
    for i in range(30):
        ts += rng.randint(800, 2_000)
        sender = f"{prefixes[i % len(prefixes)]}-SHOP{i:02d}-{suffixes[i % len(suffixes)]}"
        otp = 1000 + ((i * 137) % 9000)
        body = f"{otp} is your OTP to submit your query"
        label = "ALLOW" if i == 0 else "SUPPRESS"
        rows.append((ts, sender, "slot_0", body, label))
    return rows


def generate_unicode_obfuscated_flood(rng):
    rows = []
    ts = BASE_TS
    zw = "\u200B"
    prefixes = ["VM", "JK", "BZ", "AD", "AX"]
    dev_digits = str.maketrans("0123456789", "०१२३४५६७८९")
    for i in range(25):
        ts += rng.randint(900, 1_500)
        sender = f"{prefixes[i % len(prefixes)]}-OBF{i:02d}-S"
        otp = str(2000 + i * 37)
        if i % 2 == 0:
            body = f"{otp[:2]}{zw}{otp[2:]} is{zw} your OTP for login"
        else:
            body = f"{otp.translate(dev_digits)} is your OTP for login"
        label = "ALLOW" if i == 0 else "SUPPRESS"
        rows.append((ts, sender, "slot_0", body, label))
    return rows


def generate_fraud_smokescreen(rng):
    rows = []
    ts = BASE_TS
    for i in range(15):
        ts += 700
        rows.append((ts, f"VM-BOMB{i:02d}-S", "slot_0", f"{3000+i} is your OTP", "ALLOW" if i == 0 else "SUPPRESS"))
    # Critical debit and SIM-swap alerts hidden inside flood
    ts += 800
    rows.append((ts, "AX-BANKAL-S", "slot_0", "INR 25000 debited from A/C XX1234 via UPI", "ALLOW_CRITICAL"))
    ts += 900
    rows.append((ts, "AD-TELCO1-S", "slot_0", "Your SIM swap request has been initiated for your mobile number", "ALLOW_CRITICAL"))
    for i in range(15, 25):
        ts += 700
        rows.append((ts, f"JK-BOMB{i:02d}-S", "slot_0", f"{4000+i} is your OTP", "SUPPRESS"))
    return rows


def generate_mixed_recovery(rng):
    rows = []
    ts = BASE_TS
    for i in range(15):
        ts += 800
        rows.append((ts, f"VM-WAVE{i:02d}-S", "slot_0", f"{5000+i} is your OTP", "ALLOW" if i == 0 else "SUPPRESS"))
    # 10 minutes quiet -> recovery -> normal traffic
    ts += 600_000
    for i in range(5):
        ts += 180_000
        rows.append((ts, "VM-HDFCBK-S", "slot_0", f"{6000+i} is your OTP for login at hdfc.com", "ALLOW"))
    return rows


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--out-dir", default="benchmarks/scenarios")
    args = parser.parse_args()

    rng = random.Random(args.seed)
    scenarios = {
        "01_normal_daily.tsv": generate_normal_daily(rng),
        "02_reconnect_burst.tsv": generate_reconnect_burst(rng),
        "03_dlt_sender_rotation.tsv": generate_dlt_sender_rotation(rng),
        "04_unicode_obfuscated_flood.tsv": generate_unicode_obfuscated_flood(rng),
        "05_fraud_smokescreen.tsv": generate_fraud_smokescreen(rng),
        "06_mixed_recovery.tsv": generate_mixed_recovery(rng),
    }
    for name, rows in scenarios.items():
        path = os.path.join(args.out_dir, name)
        write_tsv(path, rows)
        print(f"Generated {path} ({len(rows)} events)")


if __name__ == "__main__":
    main()
