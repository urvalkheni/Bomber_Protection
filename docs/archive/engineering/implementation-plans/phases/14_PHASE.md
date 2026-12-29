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

Improve Bomber_Protection's user experience and complete the essential default SMS application functionality.

Inspect the existing XML layouts and activities before deciding whether modernization is necessary.

Create or improve:

- Protection dashboard.
- Normal SMS inbox.
- Conversation view.
- Message composition.
- SMS sending and delivery status.
- Supported MMS functionality.
- Quarantine and restoration.
- Campaign timeline.
- Critical fraud alerts.
- Trusted senders.
- Expect OTP controls.
- Call-protection settings.
- Protection settings.
- Device diagnostics.
- Privacy and retention settings.
- Forensic export.

Implement:

- Functional Quick Settings tile.
- Emergency protection controls.
- Clear permission onboarding.
- Protection health indicators.
- Dark and light themes.
- Accessible navigation.
- Appropriate loading and empty states.
- Efficient rendering for large message histories.
- Safe confirmation for destructive actions.
- Clear explanations for protection decisions.

Complete ComposeSmsActivity, HeadlessSmsSendService, and MMS-related components according to supported platform requirements.

Do not retain misleading compatibility stubs while claiming full daily-driver functionality.

Preserve XML unless a documented benefit justifies incremental Kotlin or Compose adoption.

Acceptance criteria:

- Core messaging workflows are functional.
- Protection controls are understandable.
- Users can recover incorrectly filtered messages.
- UI remains responsive with large synthetic histories.
- Accessibility and navigation checks pass.
- Unsupported messaging capabilities are clearly disclosed.