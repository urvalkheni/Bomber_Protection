# Open-Source Landscape

Overview of open-source repositories across device-level protection, server-side rate limiting, SMS gateways, and telecom signaling stacks.

## 1. Device-Level & Rate-Limiting Building Blocks

| Repository | Language / Stack | What It Does | Relevance to `Bomber_Protection` |
| :--- | :--- | :--- | :--- |
| **`urvalkheni/Bomber_Protection`** | Java (Android) | Real-time OTP spam/bombing detection using risk scoring, sender clustering, and behavioral analysis. Classifies SMS as `ALLOW` / `SILENCED` / `QUARANTINED` (plus `BLOCKED` / `LOCKDOWN` states). Targets rotating-sender-ID bombing. | **This project** — the only purpose-built open-source device-level SMS bomber defense repo. |
| **`mehdihck/SMS-RateLimit-Lab`** | Python | Local-only simulator for studying OTP throttling, HTTP `429` behavior, and header-based rate-limit validation. No actual SMS sent. | Useful reference for understanding attacker/defender HTTP OTP endpoint behavior. |
| **`cploutarchou/Simple-SMS-server-In-Python`** | Python + Twilio + Redis | Lightweight SMS server with built-in duplicate and abuse prevention via Redis rate limiting. | Reference implementation for Redis-backed OTP throttling. |
| **`mailgun/gubernator`** | Go | High-performance rate-limiting microservice (token bucket / leaky bucket). Can be placed in front of any OTP endpoint for per-IP / per-phone throttling. | Industry-grade building block for server-side OTP rate limiting. |
| **`eros1sh/smsgateway`** | Android / SMPP | Self-hosted SMS gateway that turns Android phones into SMS senders, with built-in per-device rate limiting, SMPP server, and OTP brute-force protection. | Useful for local/lab SMS bombing simulation and SMPP testing. |

## 2. Telecom & Signaling Stacks (Low-Level / Carrier Simulation)

| Project | Stack | What It Does |
| :--- | :--- | :--- |
| **`3eAI-Labs/ss7-3eai-gateway`** | SS7 (M3UA/SCCP/TCAP/MAP) + NATS | Full SS7 signaling gateway (AGPL-3.0). Supports sending/receiving SMS, HLR queries, USSD, and acting as an HLR. Applications communicate via NATS. |
| **`osmocom`** | C (GSM/UMTS/LTE) | Full open-source cellular stack including BSC, MSC, HLR, VLR, SMSC (`osm-smsc`), and SS7/MAP. Enables running a complete mini carrier in software. |
| **`smpp` libraries** | Python / Go | SMPP (Short Message Peer-to-Peer) protocol implementations — the TCP/IP protocol SMS gateways use to talk to external applications (ESMEs), e.g., Twilio, MSG91. |

## Summary

- **Device-level**: `urvalkheni/Bomber_Protection` is the only dedicated open-source Android solution.
- **Server/API-level**: No single "anti-SMS-bomber" repo exists; production systems wire together building blocks like `gubernator` (or Redis sliding window) + CAPTCHA + geo-restrictions + provider spend caps.
