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

Prepare Bomber_Protection for its next stable open-source release after the final integration audit.

Tasks:

- Verify all release-blocking findings are resolved.
- Determine an appropriate version name and version code.
- Produce a reproducible release build.
- Configure release signing without exposing private keys.
- Verify APK signatures and final manifest permissions.
- Generate SHA-256 checksums.
- Generate a software bill of materials where supported.
- Review release optimization and R8 configuration.
- Verify release behavior independently from debug builds.
- Update README.md with verified functionality.
- Update CURRENT_SYSTEM_REPORT.md.
- Update architecture diagrams and folder structure.
- Update CHANGELOG.md.
- Update PRIVACY.md, SECURITY.md, and CONTRIBUTING.md.
- Document installation, onboarding, permission requirements, and recovery procedures.
- Document Android and OEM compatibility.
- Clearly explain Full Protection and Companion Protection limitations.
- Publish verified benchmark results and methodology.
- Include competitor acknowledgments and required license notices.
- Prepare GitHub release notes.
- Prepare a release checklist and rollback procedure.
- Review applicable app-store SMS permission requirements without claiming guaranteed approval.

Prepare release artifacts and documentation for review.

Do not publish a public release, create a final release tag, or merge into main without explicit approval.

Acceptance criteria:

- Verified release APK.
- Checksums and signing verification.
- No unresolved release-blocking defects.
- Accurate user documentation.
- Reproducible engineering and research evidence.
- Explicitly documented residual limitations.