# Phase 20 — Independent audit

**Baseline release status: not ready.** The core tests and synthetic replay were verified. Android build and runtime evidence remain open. The read-only audit found a compile blocker, two plaintext storage paths and recoverability gaps in suppression and journal handling.

| Phase | Dependency and next work |
| --- | --- |
| 21 | Fix the unevaluated delivery recovery branch, add a regression and run the Android build gate with SDK 34. |
| 22 | After build recovery, wire incident lifecycle, baseline persistence, local retention and user-triggered reporting. Verify existing diagnostics and recovery entry points. |
| 23 | Encrypt both quarantine and journal bodies, migrate existing data and validate restore, export and erase behavior. Coordinate with delivery state changes. |
| 24 | Make provider outcomes explicit. Exercise failed writes, duplicates, interrupted delivery, role loss, multi-SIM and broadcast deadlines. Evaluate coordinator extraction only if it makes these guarantees easier to verify. |
| 25 | Add requirement-to-test traceability, Room regression coverage, instrumentation and stronger CI gates. |
| 26 | Investigate the 14 missed events and expand deterministic held-out evaluation. Include concurrent legitimate OTPs, critical alerts amid a flood and a slow synthetic campaign from things.md. |
| 27 | Measure JVM hot paths and Android receiver, storage and UI overhead before optimizing. |
| 28 | Install the verified APK, run the workflow matrix on authorized targets and record emulator and physical-device evidence separately. |
| 29 | Validate SMS workflows and disclose the default-role impact on MMS and RCS before onboarding. Keep network permission policy intact. |
| 30 | Independently revalidate the original and stabilization findings against the corrected implementation and test results. |
| 31 | Reconcile release, privacy, architecture and compatibility claims with observed evidence. |
| 32 | Qualify signed artifacts, verify permissions and checksums, and assess every release gate without publishing or tagging. |

`plans.md` governs phase order. The matching items in `things.md` are represented above. Device validation uses supported local test facilities and synthetic inputs. Optional additions are deferred until the final sanity check.

The Phase 20 deliverables contain the baseline source map, feature evidence, disconnected code, build results, security gaps and finding revalidation. The status at initial audit capture was `audit/20-independent-audit`, the pre-existing staged deletion of `build_log.txt`, the existing untracked planning and research files, and these new untracked reports. The archived baseline reproduced the compiler error after SDK setup. The read-only audit is complete. Android build recovery remains a Phase 21 requirement.
