# Engineering Archive (`docs/archive/`)

This directory preserves the historical engineering, audit, implementation-plan, and stabilization records for **Bomber_Protection (SMS Shield)** across Phases `00`–`32`.

## Directory Mapping

| Archived Path | Original Location | Phases | Contents |
| :--- | :--- | :---: | :--- |
| `engineering/baseline-audit/` | `Audit/` | `00` | Initial read-only repository discovery, architecture map, and baseline `FINDINGS_REGISTER.json` (`F-001`–`F-018`) |
| `engineering/phase-reports/` | `reports/phases/` | `00`–`19` | Point-in-time completion reports for initial development and v3.0.0 feature phases |
| `engineering/final-audit/` | `Final_Audit/` | `18` | Pre-stabilization integration and security audit (`FINAL_FINDINGS_REGISTER.json`) |
| `engineering/stabilization/` | `Stabilization/` | `20`–`32` | Stabilization audit, build recovery, quarantine crypto, lifecycle, test architecture, evaluation, device validation, MASVS/MASTG security audit, docs reconciliation, and release qualification (`SBOM.json`) |
| `engineering/implementation-plans/` | `Upgradation_Plan/` | `00`–`32` | Original phase prompts, planning notes (`plans.md`), and task checklists (`things.md`) |
| `engineering/ALL_20_PHASES_SUMMARY.md` | `ALL_20_PHASES_SUMMARY.md` | `00`–`19` | Historical summary of the first 20 engineering phases |
| `engineering/PHASE_INDEX.md` | *(Generated in Phase 33)* | `00`–`32` | Unified index of all 33 engineering phases |

## Authoritative vs. Historical Documents

- **Authoritative for the current codebase:**
  - [README.md](../../README.md)
  - [CURRENT_SYSTEM_REPORT.md](../../CURRENT_SYSTEM_REPORT.md)
  - [docs/architecture/ARCHITECTURE.md](../architecture/ARCHITECTURE.md)
  - [docs/threat_model/THREAT_MODEL.md](../threat_model/THREAT_MODEL.md)
  - [docs/android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md](../android_compatibility/DEVICE_COMPATIBILITY_MATRIX.md)
  - [docs/release/RELEASE_CHECKLIST_AND_ROLLBACK.md](../release/RELEASE_CHECKLIST_AND_ROLLBACK.md)
- **Important Note on Historical Release-Readiness Statements:**
  Point-in-time reports inside `baseline-audit/`, `final-audit/`, and `phase-reports/` reflect the verification status at the time those phases were written. They **must not** be treated as current release-readiness verification. See `engineering/stabilization/32_Release_Qualification/RELEASE_QUALIFICATION_REPORT.md` and `CURRENT_SYSTEM_REPORT.md` for the latest qualification status and known local SDK-34 / emulator blockers.
