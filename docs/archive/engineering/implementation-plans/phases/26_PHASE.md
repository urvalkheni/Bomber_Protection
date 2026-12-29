# Bomber_Protection — V3 Stabilization & Production Validation

Workspace: `<repo-root>`

Act as a senior Android platform engineer, software security architect, quality assurance engineer, and cybersecurity researcher.

The previous 20 engineering phases have been implemented, but independent verification identified an Android compile blocker, disconnected functionality, incomplete security integration, and insufficient runtime validation.

The objective is not to introduce unnecessary new features. The objective is to make the existing implementation correct, integrated, tested, secure, and release-ready.

## Mandatory Workflow

- Inspect Git status, current branch, commit, and existing user modifications.
- Read the previous phase reports, Audit/, Final_Audit/, docs/, Hunt/, and Upgradation_Plan/.
- Verify actual implementation before modifying anything.
- Do not duplicate existing functionality.
- Create a dedicated branch for each phase from the approved integration baseline.
- Preserve Java 17 and the existing modular architecture.
- Avoid unnecessary language migrations or dependencies.
- Run the relevant baseline build and tests.
- Implement only verified corrections.
- Review all changes and run regression tests.
- Commit and push only after required verification succeeds.
- Do not automatically merge into main.

## Evidence Classification

Classify every feature using these independent verification levels:

- E0: Missing or disconnected.
- E1: Source implementation exists.
- E2: Compiles successfully.
- E3: Automated tests pass.
- E4: Android emulator verification.
- E5: Authorized physical-device verification.

Do not claim E4 or E5 based on JVM tests or source inspection.

## Mandatory Android Verification

For implementation phases affecting the Android app, attempt:

`./gradlew :shield-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon`

Run instrumentation tests when an authorized emulator or device is available.

Record exact blockers if required tooling or devices are unavailable.

A passing standalone JVM test suite does not compensate for a failing Android build.

## Safety

- Use synthetic events, offline replay, and authorized test devices.
- Never generate real SMS floods or unsolicited calls.
- Never invoke third-party OTP endpoints for testing.
- Preserve legitimate messages.
- Maintain recoverable quarantine.
- Do not expose sensitive message bodies, OTPs, or credentials.
- Preserve zero INTERNET permission in the application.
- Do not bypass Android platform security restrictions.

## Deliverables

Create a report under `Stabilization/` for each phase.

Include source evidence, changes, verification commands, actual results, unresolved blockers, acceptance criteria, and final Git status.

Do not mark a phase complete if its mandatory acceptance criteria are unresolved.


main:

Perform a rigorous evaluation of the current detection engine.

The existing benchmark contains 145 synthetic events, with 77 true positives, 14 false negatives, 54 true negatives, and zero false positives.

Tasks:

- Reproduce the existing benchmark exactly.
- Investigate every false-negative event.
- Distinguish detection warm-up from missed established campaigns.
- Verify the benchmark's event-level labeling and decision semantics.
- Add campaign-level detection metrics.
- Expand synthetic scenarios to include realistic normal traffic, legitimate reconnect bursts, concurrent OTP requests, multilingual messages, financial alerts, and diverse campaign patterns.
- Introduce deterministic datasets at multiple scales.
- Separate tuning datasets from held-out evaluation datasets.
- Prevent template-level and campaign-level evaluation leakage.
- Evaluate uncertainty and confidence intervals.
- Evaluate detection latency, precision, recall, F1, false-positive rate, and critical-message preservation.
- Compare static and adaptive detection.
- Perform ablation studies to measure the contribution of each major detection signal.
- Optimize thresholds only when supported by evaluation evidence.

Use local synthetic events and authorized offline datasets only.

Do not generate real SMS floods.

Do not optimize solely for recall at the expense of legitimate-message preservation.

Produce baseline-versus-candidate reports with reproducible commands.

Acceptance criteria:

- Existing benchmark reproduced.
- All missed events investigated.
- Expanded held-out evaluation available.
- Detection changes supported by measured evidence.
- No unsupported production accuracy claims.