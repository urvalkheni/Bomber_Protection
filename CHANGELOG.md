# Changelog

All notable changes to `Bomber_Protection` will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- Phase 00 baseline repository and security audit (`Audit/`).
- Phase 01 engineering foundation: Gradle 8.7 Wrapper (`gradlew`, `gradlew.bat`), version catalog (`gradle/libs.versions.toml`), `android-ci.yml` and `security-checks.yml` workflows, `tools/apk_verification/` permission and signature verification scripts, governance docs (`CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`, `ROADMAP.md`), and Architecture Decision Records (`docs/adr/`).

## [2.0.0-prototype] - 2026-03-06
### Added
- Rotating-sender detection engine (`ShieldEngine.java`) with DLT clustering, digit-stripped template hashing, Shannon entropy, and `NORMAL -> SUSPICIOUS -> ATTACK -> LOCKDOWN` escalation.
- Room persistence (`shield.db` v2) with `attack_logs`, `sender_cluster_reputation`, and `campaign_fingerprint`.
- Forensic CSV/JSON export and quarantine restore workflow.
