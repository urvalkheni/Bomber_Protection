# 04 — Competitor Feature Gaps

Derived from [Hunt/](../Hunt/README.md) across 7 cloned repositories and 6 REA-verified APKs.

| Capability | Competitor(s) | License | `Bomber_Protection` Status | Priority |
| :--- | :--- | :--- | :--- | :---: |
| Fraud-smokescreen alert (bank debit / UPI / SIM-swap during flood) | `SMS-Bomb-Shield` | Apache-2.0 | Missing | **P1** |
| Call-bombing protection (`CallScreeningService`) | `SMS-Bomb-Shield`, `SpamBlocker` | Apache-2.0 / MIT | Missing | **P1** |
| NFKC + zero-width strip + non-ASCII digit folding | `anti-sms-bomb` | GPL-3.0 | Missing | **P1** |
| DLT `-[STPG]` suffix stripping | `anti-sms-bomb`, `SMS-Bomb-Shield` | GPL-3.0 / Apache-2.0 | Partial (`clusterKey` strips prefix only) | **P1** |
| Lockscreen sensitivity tightening | `SpamBlocker` | MIT | Missing | **P1** |
| Android 15+ redacted notification fallback | `anti-sms-bomb` | GPL-3.0 | Missing | **P1** |
| CSV formula-injection neutralization | `SMS-Bomb-Shield` | Apache-2.0 | Missing | **P1** |
| 1909 / 1930 / Chakshu reporting shortcuts | `SMS-Bomb-Shield` | Apache-2.0 | Missing | **P1** |
| Zero-network CI `aapt2` verification gate | `RemoveSpammers` | MIT | Missing | **P1** |
| Quick Settings `TileService` toggle | `AntiBomber` | GPL-3.0 | Missing | **P1** |
| Full SMS/MMS client (Fossify Messages base) or Companion Mode | `AntiBomber` / `anti-sms-bomb` | GPL-3.0 | Missing (stubs only) | **P2** |
| Practice flood simulation test | `anti-sms-bomb` | GPL-3.0 | Missing | **P2** |

*License note:* `SpamBlocker`/`RemoveSpammers` (MIT) and `SMS-Bomb-Shield` (Apache-2.0) are permissive; `anti-sms-bomb`, `AntiBomber`, and `OpenShield` are GPL-3.0 (strong copyleft—do not copy code directly without GPL-3.0 compliance; re-implement concepts independently).
