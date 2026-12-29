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

Act as an independent Android application security auditor.

Do not assume previous security findings are resolved.

Audit the complete current implementation against applicable OWASP MASVS and MASTG guidance.

Inspect:

- Exported Android components.
- Intent and URI handling.
- Broadcast permissions.
- PendingIntent security.
- FileProvider access.
- Sensitive storage.
- Quarantine encryption.
- Key management.
- Database migrations.
- Backup exclusions.
- Notification privacy.
- Logs and exports.
- Data erasure.
- Dependency and supply-chain security.
- Release configuration.
- Concurrency and race conditions.
- Resource exhaustion.
- Malformed SMS parsing.
- Unicode normalization collisions.
- Sender identity ambiguity.
- Trust poisoning.
- Behavioral baseline poisoning.
- False-positive recovery.
- Fail-open and fail-safe boundaries.

Use local synthetic security test cases and authorized environments only.

Identify findings with severity, reproducible evidence, affected source locations, impact, recommended correction, and regression requirements.

Revalidate previous findings F-001 through F-018 and all Stabilization findings.

Create an independent security findings register.

Do not mark a finding resolved without evidence of the correction and relevant verification.

Fix critical and high-priority confirmed issues in separately scoped changes.