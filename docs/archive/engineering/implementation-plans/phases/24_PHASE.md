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

Perform a deep correctness audit of all Android messaging and lifecycle paths.

Focus on SmsReceiver, SmsDeliveryCoordinator, SmsInboxWriter, AppExecutors, IncomingSmsNotifier, ShieldEngine adapter, SettingsStore, and persistence repositories.

Tasks:

- Verify ALLOW, SILENCED, QUARANTINED, and BLOCKED execution.
- Verify Shield OFF behavior.
- Verify inbox insertion and notification consistency.
- Audit the 200-item executor queue and broadcast processing deadlines.
- Verify overflow behavior without blocking the main thread.
- Verify PendingResult completion in every path.
- Audit concurrent receiver processing.
- Verify multipart SMS reconstruction.
- Verify dual-SIM subscription handling.
- Audit the 10-second duplicate guard for accidental suppression of legitimate identical messages.
- Verify durable delivery records and reconciliation.
- Test interruptions between Room writes and SMS-provider insertion.
- Test process termination, restart, role revocation, permission loss, and storage failure.
- Verify notification matching does not cancel unrelated messages.
- Verify fail-open behavior under engine and database failures.
- Verify quarantine restoration is idempotent.

Introduce fault-injection tests where practical.

Acceptance criteria:

- No silent message loss in defined failure scenarios.
- No unnecessary duplicate insertion.
- No unbounded queues.
- No main-thread database operations.
- Correct recovery after interrupted delivery.
- Android build and relevant runtime tests pass.