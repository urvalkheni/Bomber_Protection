# Server-Side Defense & Production Systems

## 1. Consensus Server-Side Defense Architecture

Security vendors (Adaptive, Cyble, Foresiet) converge on a **layered defense** on the OTP endpoint itself:

```text
┌─────────────────────────────────────────────────────────┐
│  Client (Browser / App)                                 │
│  └─ CAPTCHA (reCAPTCHA v3 / Cloudflare Turnstile)       │
└──────────────────────┬──────────────────────────────────┘
                       ▼
┌─────────────────────────────────────────────────────────┐
│  API Gateway / WAF                                      │
│  └─ Per-IP rate limit (e.g., 5 req/hr)                  │
│  └─ Bot detection / User-Agent validation               │
└──────────────────────┬──────────────────────────────────┘
                       ▼
┌─────────────────────────────────────────────────────────┐
│  Application Layer (Backend)                            │
│  └─ Per-phone rate limit (e.g., 3 OTPs / 15 min)        │
│  └─ Cooldown + exponential backoff on resend            │
│  └─ Honeypot fields / behavioral analysis               │
│  └─ Country / geo restrictions on destination           │
└──────────────────────┬──────────────────────────────────┘
                       ▼
┌─────────────────────────────────────────────────────────┐
│  SMS Provider (Twilio, MSG91, etc.)                     │
│  └─ Spending caps (daily / monthly)                     │
│  └─ HMAC request signing + IP whitelist                 │
└─────────────────────────────────────────────────────────┘
```

### Key Design Decisions
- **Server-side rate limiting**: Must use Redis sliding window or token bucket (`gubernator`). Client-side checks are trivially bypassed.
- **Eliminate the attack surface**: Prefer phishing-resistant MFA (FIDO2 / WebAuthn / passkeys / authenticator apps) over SMS OTP whenever possible.
- **Spend anomaly monitoring**: A sudden 10× spike in SMS spend typically indicates active bombing or Artificially Inflated Traffic (AIT) / SMS pumping.

---

## 2. Production Systems in Industry

### Google — reCAPTCHA SMS Defense (Google Cloud Fraud Defense)
Live production API for scoring SMS toll fraud / bombing risk before dispatching an SMS.
- **Flow**:
  1. Client calls `grecaptcha.enterprise.execute()` → receives token.
  2. Backend sends token + E.164 phone number to Google's assessment API.
  3. API returns a `0.0–1.0` risk score (`1.0` = high confidence of SMS toll fraud).
  4. Backend blocks SMS dispatch above a configured threshold (e.g., `0.3`).
- **Signals**: Phone number reputation, velocity/frequency patterns, device telemetry (JS/SDK), known AIT patterns.
- **Integration**: Firebase Auth, Identity Platform, or custom REST backend.
- **Reference**: [Google Cloud reCAPTCHA SMS Fraud Detection](https://docs.cloud.google.com/recaptcha/docs/sms-fraud-detection)

### Microsoft — Entra ID Telephony Fraud Protections
Built directly into Microsoft Entra ID (Azure AD) rather than sold standalone:

| Layer | Mechanism |
| :--- | :--- |
| **Heuristics** | Unusual call/SMS volumes, repeated attempts |
| **ML Models** | Per-transaction risk scoring |
| **Risk Signals** | High-risk geo/carrier patterns, known abusive behavior |
| **Throttling** | Per-number rate limits, resend cooldowns |
| **Regional Opt-in** | High-risk country codes require explicit admin opt-in |
| **Phone Reputation** | Number-level trust score |

- **Native Apps**: Microsoft recommends placing a third-party fraud provider (Human Security / Prove) + WAF in front of Entra ID:
  `Native App → Fraud Provider (risk score) → WAF (allow/block) → Entra ID (issues OTP)`
- **Deprecation Notice**: Microsoft is deprecating SMS-based authentication for Entra ID tenants starting **Feb 1, 2027**, migrating users to FIDO2 / Authenticator apps.
- **Reference**: [Microsoft Entra ID Regional Opt-In](https://learn.microsoft.com/en-us/entra/identity/authentication/concept-mfa-regional-opt-in)

### Sinch — Smish-Checker + Fraud Guard
Global SMS provider (60+ countries) with both published research and commercial tooling:
- **Smish-Checker (WACV 2025)**: Zero-training framework (no labeled dataset required):
  1. Cluster **12.5M messages → 17K campaigns** (99% volume reduction).
  2. Label key campaigns via LLM in-context learning.
  3. Propagate labels via graph structure to neighboring messages/campaigns.
- **Fraud Guard (Commercial)**: Real-time AIT/pumping detection + Number Lookup (carrier, line type, porting status). Reportedly blocked 398M+ fraud attempts ($46M+ saved).
- **Reference**: [Smish-Checker Paper (WACV 2025)](https://openaccess.thecvf.com/content/WACV2025W/AI4MFDD/papers/Schwarz_Zero-training_fraud_detection_in_a_large_messaging_platform_WACVW_2025_paper.pdf)

---

## 3. Quick Selection Guide

| Scenario | Recommended Approach |
| :--- | :--- |
| Drop-in risk scoring API | Google reCAPTCHA SMS Defense |
| Azure / Entra ID ecosystem | Built-in telephony protections + Human Security / Prove for native apps |
| Custom ML / spam pipeline | Smish-Checker (zero-training clustering + LLM) or 153K SMS scam dataset |
| SMS provider / aggregator | Sinch Fraud Guard architecture (AIT detection + Number Lookup) |
| Long-term elimination | FIDO2 / WebAuthn / Passkeys / Authenticator apps |
