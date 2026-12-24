# Benchmark Methodology

## 1. Reproducible Commands

```bash
./gradlew :shield-core:classes --no-daemon
python3 tools/simulation/event_generator.py --seed 42
python3 tools/dataset_processing/validate_and_anonymize.py
python3 tools/threshold_tuning/evaluate_benchmarks.py
```

## 2. Evaluation Protocol
- Each scenario TSV is replayed sequentially into a fresh `CoreShieldEngine` via `com.smsshield.core.bench.BenchmarkReplayCli`.
- Both `adaptive` (`DetectionConfig.defaults()`) and `static` (`DetectionConfig.staticBaseline()`) modes are evaluated against identical inputs.
- **Metrics:** Precision, Recall, F1, False-Positive Rate (`FPR`), Critical-Message Preservation (`ALLOW_CRITICAL`), and per-event JVM latency (`P50`, `P95`, `P99` in milliseconds).

## 3. Limitations
- Pure-JVM replay measures `CoreShieldEngine` logic and latency without Android `Binder`/`Room`/`ContactsContract` overhead.
- P99 latency (~36 ms) includes cold-start JVM classloading/JIT warmup on the first message per scenario process.
- Synthetic scenarios do not replace physical-device testing or large-scale real-world corpora.
