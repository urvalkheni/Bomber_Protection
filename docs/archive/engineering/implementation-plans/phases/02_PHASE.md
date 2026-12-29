# Bomber_Protection — Global Engineering Instructions

Repository: `<repo-root>`

Act as a senior Android engineer, cybersecurity architect, software security researcher, and quality assurance engineer.

Our objective is to transform Bomber_Protection into a reliable, offline-first, privacy-preserving, research-backed mobile communication defense application.

## Mandatory Workflow

1. Inspect the current repository, Git status, branch, commit, and existing implementation.
2. Read README.md, CURRENT_SYSTEM_REPORT.md, docs/, Hunt/, Audit/, and previous phase reports wherever available.
3. Run the existing build and relevant tests before making changes.
4. Verify whether every requested feature is already implemented.
5. Classify requirements as IMPLEMENTED, PARTIAL, MISSING, NOT APPLICABLE, or REQUIRES DEVICE TESTING.
6. Do not duplicate working functionality.
7. Preserve existing user modifications.
8. Create a dedicated phase branch from the approved integration baseline.
9. Implement only verified missing functionality and necessary corrections.
10. Run relevant unit, integration, security, and regression tests.
11. Review the final Git diff.
12. Update relevant documentation.
13. Commit and push the phase branch only after successful verification.
14. Do not automatically merge into main.

## Technology Decisions

- Preserve Java 17 as the primary detection-engine language.
- Introduce Kotlin only where it provides a clear Android engineering benefit.
- Use Python for offline research, simulations, datasets, and benchmarking.
- Use Room and SQLite for persistent storage.
- Preserve existing XML interfaces until the dedicated UI phase.
- Do not introduce Rust, C++, JNI, cloud services, or unnecessary dependencies without documented justification.
- Maintain zero INTERNET permission in the release application unless explicitly approved otherwise.

## Safety Requirements

- Never generate real SMS floods.
- Never interact with third-party OTP endpoints for testing.
- Never perform unsolicited calls or messages.
- Use synthetic events, local replay, emulators, and authorized test devices.
- Prevent irreversible legitimate-message loss.
- Do not expose OTPs or sensitive message bodies in logs.
- Do not weaken Android security controls.
- Respect competitor licenses and attribution requirements.

## Verification Rules

Never fabricate test results, benchmark metrics, compatibility claims, or implementation evidence.

Distinguish between:

- Verified through source inspection.
- Verified through automated tests.
- Verified through emulator testing.
- Verified through physical-device testing.
- Not yet verified.

If a build or test cannot run, document the exact blocker.

## Phase Report

Create a report under `reports/phases/` containing:

- Phase name and branch.
- Starting commit.
- Existing implementation discovered.
- Confirmed issues.
- Changes implemented.
- Files created, modified, or moved.
- Architectural decisions.
- Tests executed and actual results.
- Security and privacy implications.
- Remaining limitations.
- Acceptance criteria status.
- Final commit and push status.

Do not mark the phase complete if critical acceptance criteria remain unresolved.

Stop and report any unexpected destructive changes, incompatible migrations, or major architectural conflicts before proceeding.

main:

Establish comprehensive automated testing for Bomber_Protection before modifying detection algorithms.

Inspect ShieldEngine.java, SettingsStore.java, SmsReceiver.java, AttackLogStore.java, and Room persistence components.

Tasks:

- Configure JVM unit testing using compatible JUnit and mocking tools.
- Introduce test seams for Android-dependent functionality where necessary.
- Introduce controllable clocks for deterministic time-window testing.
- Create synthetic SMS event fixtures.
- Capture current risk-scoring and escalation behavior through characterization tests.
- Test normal traffic, legitimate reconnect bursts, repeated templates, diverse senders, OTP groups, trusted contacts, and Expect OTP behavior.
- Test primary OTP selection and late primary override.
- Test sliding-window expiration and escalation transitions.
- Test malformed input, empty messages, multipart SMS, Unicode, and duplicate events.
- Add Room DAO and migration tests.
- Add quarantine restoration and notification-matching tests.
- Establish Android instrumentation testing where needed.
- Add test coverage reporting.
- Create reusable regression fixtures.

Clearly distinguish tests that document existing behavior from tests that assert desired safety behavior.

Do not silently change thresholds merely to make tests pass.

Record known defects as failing or explicitly tracked regression cases without hiding them.

Acceptance criteria:

- Deterministic automated tests.
- Reproducible test commands.
- Baseline behavior documented.
- Critical safety scenarios covered.
- Test failures and coverage gaps explicitly reported.