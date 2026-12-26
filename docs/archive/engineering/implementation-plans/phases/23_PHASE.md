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
Correct the gap between the existing QuarantineCrypto helper and actual Room message storage.

Audit all paths that store, read, display, restore, export, migrate, or delete sensitive SMS content.

Tasks:

- Verify Android Keystore key generation and AES-GCM implementation.
- Integrate authenticated encryption into the actual quarantine persistence path.
- Ensure unique nonces and appropriate authentication context.
- Introduce versioned encrypted-record formats.
- Implement a safe migration for existing plaintext quarantine records.
- Handle interrupted migrations.
- Handle key invalidation, missing keys, and decryption failures.
- Ensure encryption failures do not silently discard legitimate messages.
- Preserve authorized quarantine restoration.
- Audit temporary plaintext exposure.
- Audit Room databases, WAL files, exports, logs, preferences, and backups.
- Implement privacy-preserving export defaults.
- Verify complete local-data erasure, including relevant cached state and scheduled work.
- Document the limitations of secure deletion on flash storage.

Do not invent custom cryptography.

Do not claim encryption at rest merely because a cryptographic helper exists.

Acceptance criteria:

- New quarantine records do not store plaintext message bodies.
- Existing data migration is tested.
- Restore and authorized viewing work correctly.
- Encryption failure behavior is recoverable.
- Sensitive exports require appropriate user intent.
- Database inspection and Android tests provide actual evidence.