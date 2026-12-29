# Bomber Protection (`SMS Shield`) — Documentation Index

This directory contains architecture, security, compatibility, release, research, and archived engineering documentation for `Bomber_Protection` (`com.smsshield.bomberprotection`).

## Active Documentation

| Section | Document | Focus |
| :--- | :--- | :--- |
| **Architecture** | [ARCHITECTURE.md](architecture/ARCHITECTURE.md) | Module layout (`shield-core` + `app`), Room schema, and detection pipeline |
| **ADRs** | [adr/0001-java-core-engine.md](adr/0001-java-core-engine.md) | Pure-Java 17 `shield-core` decision |
| | [adr/0002-offline-zero-internet-architecture.md](adr/0002-offline-zero-internet-architecture.md) | Zero-`INTERNET` offline-first architecture |
| | [adr/0003-default-sms-role-and-companion-mode.md](adr/0003-default-sms-role-and-companion-mode.md) | `ROLE_SMS` vs Companion Notification mode |
| **Security** | [THREAT_MODEL.md](threat_model/THREAT_MODEL.md) | Assets, trust boundaries, attack vectors, and mitigations |
| **Compatibility** | [DEVICE_COMPATIBILITY_MATRIX.md](android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md) | Android 8–16 & OEM behavior matrix |
| **Release** | [RELEASE_CHECKLIST_AND_ROLLBACK.md](release/RELEASE_CHECKLIST_AND_ROLLBACK.md) | Release verification checklist and rollback procedure |
| | [RELEASE_NOTES_v3.0.0.md](release/RELEASE_NOTES_v3.0.0.md) | Release notes for `v3.0.0` |

## Research & Historical Archive

- **Technical & Competitive Research:** [docs/research/README.md](research/README.md) (`open_source_landscape.md`, `server_side_defense_and_production.md`, `sms_protocol_deep_dive.md`, `research_papers_and_datasets.md`, and `competitors/`)
- **Engineering Archive (Phases 00–32):** [docs/archive/README.md](archive/README.md) and [PHASE_INDEX.md](archive/engineering/PHASE_INDEX.md)
