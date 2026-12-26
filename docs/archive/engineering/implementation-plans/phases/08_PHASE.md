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

Implement a dedicated critical-message detection and fraud-smokescreen defense subsystem.

Research existing Hunt/ findings and relevant project documentation before implementation.

Tasks:

- Introduce CriticalMessageDetector.
- Identify potentially important financial and account-security messages.
- Support categories including account debit, credit, UPI collect, transaction alerts, password changes, account recovery, SIM swap, MPIN changes, and suspicious login alerts.
- Evaluate critical messages independently from ordinary spam risk.
- Correlate critical alerts with active SMS flood campaigns.
- Introduce high-visibility fraud-smokescreen warnings.
- Preserve access to potentially important messages.
- Prevent repetitive warning notifications from becoming another flood.
- Add confidence levels and explainable classification reasons.
- Support relevant multilingual financial terminology.
- Add user-controlled alert settings.
- Add verified reporting shortcuts for appropriate Indian fraud and spam reporting services.
- Clearly distinguish suspicious content from verified financial activity.

Do not automatically trust messages merely because they contain banking keywords.

Do not automatically open URLs or initiate transactions.

Do not claim that fraud has occurred without evidence.

Acceptance criteria:

- Important financial alerts remain visible during synthetic flood scenarios.
- Critical-message warnings are understandable and bounded.
- Legitimate messages are preserved.
- Fraudulent banking-themed messages do not automatically gain trusted status.
- Classification and false-positive tests pass.