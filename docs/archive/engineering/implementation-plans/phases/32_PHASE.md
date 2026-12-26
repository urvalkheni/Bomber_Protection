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

Perform the final production release qualification for Bomber_Protection.

Do not assume the existing v3.0.0 version designation establishes release readiness.

Verify:

- All Gradle modules compile.
- Complete JVM test suite passes.
- Complete Android unit test suite passes.
- Android lint passes required gates.
- Debug APK builds and runs.
- Release APK builds and runs in an authorized environment.
- Required Room migrations pass.
- Quarantine encryption is integrated and verified.
- Legitimate SMS delivery is verified.
- Recovery and reconciliation are verified.
- Notification suppression is verified.
- Privacy and retention controls work.
- Call screening and companion protection are accurately qualified.
- Release APK permissions contain no unauthorized INTERNET permission.
- APK signing and checksums are verified.
- Dependency and security reports are complete.
- Benchmark results are reproducible.
- No unresolved release-blocking findings remain.

Generate:

- Final release qualification report.
- Verified feature matrix.
- Test evidence summary.
- Security verification report.
- Device compatibility matrix.
- Known limitations.
- Release artifacts.
- SHA-256 checksums.
- SBOM where supported.
- Release notes.
- Rollback procedure.

Determine the appropriate release version based on actual publication history and changes.

If any mandatory release gate fails, classify the build as NOT RELEASE READY.

Do not publish, tag, merge into main, or distribute a stable release without explicit approval.