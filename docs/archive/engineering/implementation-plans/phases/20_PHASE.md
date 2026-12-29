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

Perform a complete independent, read-only audit of the current Bomber_Protection v3.0.0 repository.

Do not trust the previous 20-phase completion summary without source and execution evidence.

Tasks:

1. Inspect all source files, Gradle modules, manifests, resources, tests, research tools, and CI workflows.
2. Map every production class to its actual callers and entry points.
3. Identify implemented but unreachable or disconnected functionality.
4. Identify placeholder methods, stubs, TODOs, unused classes, unused DAOs, unused entities, and incomplete integrations.
5. Trace the complete SMS lifecycle from Android receiver through detection, persistence, notification, quarantine, and restoration.
6. Trace call-screening, companion protection, fraud alerts, data erasure, retention, encryption, and incident tracking.
7. Revalidate all 18 original findings F-001 through F-018.
8. Independently verify all claims from the previous 20 phases.
9. Investigate the out-of-scope decision variable in SmsDeliveryCoordinator.java.
10. Attempt complete JVM and Android builds and tests.
11. Inspect the benchmark methodology and confusion matrix.
12. Identify discrepancies between documentation and actual behavior.

Classify every feature using E0–E5 evidence levels.

Create:

- Stabilization/20_REPOSITORY_MAP.md
- Stabilization/20_FEATURE_TRACEABILITY.md
- Stabilization/20_DEAD_CODE_REGISTER.md
- Stabilization/20_BUILD_STATUS.md
- Stabilization/20_SECURITY_GAPS.md
- Stabilization/20_VALIDATED_FINDINGS.json
- Stabilization/20_EXECUTIVE_SUMMARY.md

Do not modify application source code.

Produce a dependency-aware correction plan for phases 21–32.