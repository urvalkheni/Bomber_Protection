# Security Policy

## Supported Versions

| Version | Status |
| :--- | :--- |
| `v2.x` (current `main`) | Active development |

## Security & Privacy Guarantees

- **Zero Network Permissions:** `Bomber_Protection` does not declare `INTERNET` or `ACCESS_NETWORK_STATE`. All SMS analysis happens 100% on-device.
- **No Committed Keys:** Signing keystores (`.jks`, `.keystore`) and credentials must never be committed to Git.

## Reporting a Vulnerability

If you discover a security or privacy vulnerability (e.g., OTP leakage, quarantine bypass, CSV injection, or trust-poisoning vector):

1. **Do not** open a public issue with exploit details or real user phone numbers/OTPs.
2. Report privately to the repository maintainer via GitHub Security Advisories or private contact.
3. Include affected class/file paths, reproduction steps using synthetic inputs, and suggested remediation.
