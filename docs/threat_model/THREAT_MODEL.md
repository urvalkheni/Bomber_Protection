# Bomber_Protection — Threat Model

## 1. Protected Assets
1. **Legitimate SMS & Financial/Security Alerts:** Must never be silently dropped (`SmsDeliveryCoordinator` fail-open, `CriticalMessageDetector`).
2. **Quarantined SMS & OTPs:** Sensitive message bodies stored locally for user recovery.
3. **Trust & Reputation State:** `whitelist`, `learned_trusted_senders`, `sender_cluster_reputation`, `behavioral_baselines`.
4. **Forensic Exports:** CSV/JSON incident reports shared by the user.

## 2. Threat Actors
1. **SMS Bombing / DDoS-for-Hire Services:** Automated scripts hitting unthrottled OTP endpoints across rotating Indian DLT sender IDs (`[A-Z]{2}-[A-Z0-9]+-[STPG]`).
2. **Harassment / Call-Bombing Actors:** Pairing SMS floods with rapid repeated missed calls.
3. **Account-Takeover Smokescreen Attackers:** Burying real bank debit, UPI collect, MPIN change, or SIM-swap alerts inside an SMS flood.
4. **Trust & Baseline Poisoning Attackers:** Sending spaced benign OTPs or banking keywords to earn permanent whitelist bypass, or flooding to skew adaptive baselines.
5. **Local / Export Attackers:** Cloud backups (`allowBackup`), external-storage readers, lockscreen shoulder-surfing, and CSV formula injection in exported spreadsheets.

## 3. Trust Boundaries & Controls
- **Zero Network Boundary:** Enforced at manifest level and CI (`verify_permissions.sh` fails on `INTERNET` or Wi-Fi permissions).
- **Platform Boundary:** `SmsReceiver` (`BROADCAST_SMS`), `ShieldCallScreeningService` (`BIND_SCREENING_SERVICE`), `FileProvider` (`exported="false"`).
- **At-Rest & Export Controls:** `allowBackup="false"`, `backup_rules.xml` & `data_extraction_rules.xml` excluding `shield.db` and `shield_settings.xml`, internal `filesDir/exports/` via `FileProvider`, `VISIBILITY_PRIVATE` notifications, `QuarantineCrypto` (AndroidKeyStore AES-256-GCM), `SensitiveDataRedactor` (OTP masking + CSV formula neutralization).

## 4. Residual Risks & Limitations
- Android apps cannot prevent carriers from delivering SMS to the radio; `Bomber_Protection` controls local persistence, quarantine, and notification presentation.
- Rooted devices or physical ADB access with unlocked bootloader can inspect app-private storage.
