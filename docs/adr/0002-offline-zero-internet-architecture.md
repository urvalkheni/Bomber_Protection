# ADR 0002: Offline-First Zero-`INTERNET` Architecture

- **Status:** Accepted
- **Date:** 2026-12-24

## Context
SMS messages and OTPs are among the most sensitive data on a mobile device. Users installing an anti-spam/anti-bomber app require verifiable proof that their messages cannot leave the device.

## Decision
`Bomber_Protection` will declare **zero `INTERNET` or network/Wi-Fi permissions** in release builds, enforced by CI via `tools/apk_verification/verify_permissions.sh` (`aapt2 dump permissions`).

## Consequences
- Complete user privacy guarantee; aligns with F-Droid distribution requirements.
- All detection, clustering, and forensic logging must run 100% locally on-device.
