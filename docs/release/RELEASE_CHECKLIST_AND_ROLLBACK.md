# Release Checklist & Rollback Procedure (`v3.0.0`)

## 1. Pre-Release Checklist
- [x] All 18 baseline audit findings (`F-001`–`F-018`) resolved (`docs/archive/engineering/final-audit/FINAL_FINDINGS_REGISTER.json`).
- [x] `./gradlew :shield-core:test --no-daemon` passes (`36/36`).
- [x] `python3 tools/dataset_processing/validate_and_anonymize.py` & `evaluate_benchmarks.py` pass (`0.00%` FPR).
- [x] Zero `INTERNET` / network permissions in `AndroidManifest.xml` and no committed `.jks`/`.keystore` files.
- [ ] Run `.github/workflows/android-ci.yml` (`testDebugUnitTest`, `lintDebug`, `assembleDebug`, `assembleRelease`, `verify_permissions.sh`).
- [ ] Run `.github/workflows/release.yml` with maintainer signing secrets (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).
- [ ] Smoke-test signed `app-release.apk` on at least one physical Android device (Default SMS role, `ALLOW` inbox delivery, quarantine/restore, Quick Settings tile).

## 2. Rollback Procedure
If a critical delivery or crash regression is discovered after release:
1. Immediately pause distribution of the `v3.0.0` APK/release asset.
2. Users on-device can disable Shield Mode via the Quick Settings tile or switch Default SMS App back to their stock messaging app in Android Settings (`Apps -> Default apps -> SMS app`) without losing already-persisted inbox messages.
3. Revert the offending phase commit or publish a hotfix branch from the last known-good commit on `main`.
