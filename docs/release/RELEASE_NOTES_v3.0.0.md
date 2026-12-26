# Bomber_Protection v3.0.0 Release Notes

**Release Version:** `3.0.0` (`versionCode 3`)  
**Target SDK:** Android 14 (API 34) | **Min SDK:** Android 8.0 (API 26) | **Network Permissions:** None (`0`)

## Highlights
1. **Reliable Daily-Driver SMS Delivery:** Fail-open `goAsync()` receiver, deduplicated `Telephony.Sms.Inbox` persistence, durable delivery journal, functional compose/inbox/conversation screens, and a Quick Settings tile.
2. **Modular Pure-Java `shield-core` Engine:** 100% offline detection with `36/36` passing JVM unit tests (`0.57 ms` P50 latency on `145` synthetic benchmark events, `0.00%` false-positive rate).
3. **Fraud-Smokescreen & Call-Bombing Defense:** Surfaces bank debits, UPI collect requests, MPIN changes, and SIM-swap alerts even during `LOCKDOWN`, plus optional `CallScreeningService` call-flood silencing.
4. **Hardened Privacy & Security:** `allowBackup="false"`, internal `FileProvider` exports with OTP/phone redaction and CSV formula neutralization, `AndroidKeyStore` helper, and 1-tap DPDP data erasure.

## Operating Modes & Limitations
- **Full Protection (`ROLE_SMS`):** Full `SMS_DELIVER` interception, quarantine/restore, and body-level template/entropy/critical-alert analysis. MMS payload filtering is not supported (`MmsReceiver` discloses this).
- **Companion Mode (`NotificationListenerService`):** Preserves your existing SMS app with reduced fidelity and Android 15+ redacted-notification burst fallback; cannot quarantine raw SMS bodies.
- **Distribution Note:** Because Google Play restricts `RECEIVE_SMS` to full messaging apps and Play approval is never guaranteed, v3.0.0 prioritizes reproducible GitHub Releases / F-Droid-compatible offline builds.

## Research & Competitor Acknowledgments
This release was informed by open-source security research in `docs/research/competitors/` (architectural insights only; zero GPL-3.0 code copied):
- `aj3423/SpamBlocker` (MIT) & `hdg-agent/RemoveSpammers` (MIT) — lockscreen signal inspiration & zero-network CI `aapt2` verification gate.
- `vishpillai/SMS-Bomb-Shield` (Apache-2.0) — fraud-smokescreen alert concept, `CallScreeningService`, CSV formula neutralization, and 1909/1930 reporting shortcuts.
- `Maadhav/anti-sms-bomb` (GPL-3.0) — Unicode/DLT normalization and Android 15+ redacted-notification fallback concepts.
- `KrametDD/antibomber` (GPL-3.0) — Quick Settings tile and full SMS client UX insights.
