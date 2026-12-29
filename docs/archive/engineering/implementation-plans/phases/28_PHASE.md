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

Validate the actual compiled application using available Android emulators and authorized physical devices.

First inspect installed Android SDK packages, ADB, emulator availability, and connected devices.

Build and install the verified debug APK.

Test:

- Application launch.
- Permission onboarding.
- Default SMS role acquisition.
- Full Protection mode.
- Companion Protection mode.
- Normal incoming SMS.
- Inbox persistence.
- Notification behavior.
- Quarantine and restoration.
- Expect OTP.
- Fraud-alert presentation.
- Call-screening role and supported call scenarios.
- Quick Settings tile.
- Settings persistence.
- Process termination and restart.
- Device reboot where authorized.
- Permission revocation.
- Database migration.
- Data erasure.
- Large synthetic message histories.

Evaluate available Android versions and OEM devices.

Use Android emulator facilities and authorized local test mechanisms. Do not contact external OTP services or send unsolicited messages or calls.

Capture actual logs, screenshots, test results, and observed failures without exposing sensitive information.

Update DEVICE_COMPATIBILITY_MATRIX.md.

Acceptance criteria:

- Actual APK installation and launch verified.
- Critical messaging workflows tested on available Android environments.
- Runtime failures documented and corrected.
- Physical-device verification distinguished from emulator verification.
- Unavailable devices and unsupported scenarios remain explicitly unverified.