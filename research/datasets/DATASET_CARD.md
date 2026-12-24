# Synthetic Benchmark Dataset Card

- **Generator:** `tools/simulation/event_generator.py` (`--seed 42`)
- **Total Events:** `145` synthetic events across 6 labeled TSV scenarios in `benchmarks/scenarios/`.
- **Origin & Licensing:** 100% synthetically generated in-repo (Apache-2.0 / project license); zero real user phone numbers, zero real carrier traces, zero external OTP endpoints contacted.
- **Privacy:** All numbers (`+1555010xxxx`), DLT headers (`VM-SHOPxx-S`), and OTP tokens are synthetic placeholders.
- **Scenarios:**
  1. `01_normal_daily.tsv` (`40` events): Calm personal, delivery, and bank OTP traffic.
  2. `02_reconnect_burst.tsv` (`3` events): Legitimate 3-message tower-reconnect burst.
  3. `03_dlt_sender_rotation.tsv` (`30` events): Rotating DLT prefixes (`VM`, `JK`, `BZ`, `AD`, ...) and `-[STPG]` suffixes.
  4. `04_unicode_obfuscated_flood.tsv` (`25` events): Zero-width (`\u200B`) and Devanagari digit obfuscated OTP flood.
  5. `05_fraud_smokescreen.tsv` (`27` events): Bank debit & SIM-swap alerts embedded inside an active SMS flood.
  6. `06_mixed_recovery.tsv` (`20` events): Flood wave → 10-minute quiet period → calm traffic.
