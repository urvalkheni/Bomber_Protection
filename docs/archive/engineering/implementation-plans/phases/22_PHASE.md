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
Audit and connect implemented functionality that is not currently reachable from production workflows.

Focus on:

- CampaignIncidentTracker.
- protection_incidents database records.
- Incident lifecycle and campaign closure.
- Retention cleanup in AttackLogStore.
- ReportingHelper.
- Behavioral baseline persistence.
- Engine-state recovery.
- Delivery reconciliation.
- PrivacyPolicyManager.
- DeviceCapabilityDiagnostics.
- Any unused repositories, DAOs, policies, or service components.

For each component:

1. Verify whether a live production caller exists.
2. Determine whether the component is necessary.
3. Connect it to the correct lifecycle or remove it only when demonstrably redundant.
4. Add integration tests proving the production path invokes it.
5. Update documentation.

Implement appropriate persistent scheduling for retention cleanup, considering Android lifecycle restrictions.

Connect reporting shortcuts to explicit user-initiated UI actions.

Ensure incident tracking receives actual detection decisions and restores state after restart.

Do not introduce automatic external reporting.

Acceptance criteria:

- Required features are reachable from real application entry points.
- Integration tests demonstrate invocation.
- No orphaned critical security components.
- Unused or intentionally experimental code is clearly classified.
- Complete Android build and regression suite pass.