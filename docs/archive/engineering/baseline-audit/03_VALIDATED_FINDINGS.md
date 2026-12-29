# 03 — Validated Findings

All findings below were verified directly against source files in `app/src/main/`.

| ID | Priority | Title | Status vs. Docs/Hunt | Source Evidence |
| :--- | :---: | :--- | :--- | :--- |
| `F-001` | **P0** | `ALLOW`ed SMS not persisted to `Telephony.Sms.Inbox` | Confirmed | `SmsReceiver.java:43-71` |
| `F-002` | **P0** | No standard notification posted for `ALLOW`ed SMS | Confirmed | `SmsReceiver.java:60-70` |
| `F-003` | **P0** | `OemSmsNotificationListenerService` cancels all SMS-like notifications when Shield is ON | Confirmed | `OemSmsNotificationListenerService.java:10-24` |
| `F-004` | **P0** | `ShieldDatabase` allows main-thread queries; `SmsReceiver` runs Room + Contacts synchronously on main thread | Confirmed | `ShieldDatabase.java:47`, `SmsReceiver.java:36-70`, `ShieldEngine.java:244,1212` |
| `F-005` | **P0** | In-memory sliding windows & `currentEscalation` lost on process death | Confirmed | `ShieldEngine.java:63-78` |
| `F-006` | **P0** | Missing Gradle Wrapper (`gradlew`) and no automated tests (`app/src/test/` absent) | Confirmed | Repo root, `README.md:274` |
| `F-007` | **P0** | Role stubs (`ComposeSmsActivity`, `MmsReceiver`, `HeadlessSmsSendService`) are non-functional | Confirmed | `ComposeSmsActivity.java`, `MmsReceiver.java`, `HeadlessSmsSendService.java` |
| `F-008` | **P0** | `removePriorPrimaryOtpFromInbox` destructively deletes prior OTP from system inbox | Confirmed | `ShieldEngine.java:474,492,1141-1187` |
| `F-009` | **P0** | `unknownSenderBuckets` and `otpGroups` / `intentOtpAllowances` rely on `System.currentTimeMillis()` (vulnerable to clock jumps) | Confirmed | `ShieldEngine.java:195,213,708` |
| `F-010` | **P1** | No fraud-smokescreen detection for bank debits / UPI / SIM-swap during floods | Confirmed | `ShieldEngine.java` (absent) |
| `F-011` | **P1** | No call-bombing protection (`CallScreeningService`) | Confirmed | `AndroidManifest.xml` (absent) |
| `F-012` | **P1** | `messageHash` lacks NFKC, zero-width stripping, and non-ASCII digit folding | Confirmed | `ShieldEngine.java:964-982` |
| `F-013` | **P1** | `backup_rules.xml` is not linked in `AndroidManifest.xml` and does not exclude `shield.db` or `shield_settings.xml` | Confirmed | `AndroidManifest.xml:12`, `backup_rules.xml:1-4` |
| `F-014` | **P1** | CSV export lacks formula-injection neutralization (`=`, `+`, `-`, `@`, `\t`, `\r`) | Confirmed | `AttackLogStore.java:280-283` |
| `F-015` | **P1** | Plaintext OTPs & SMS bodies logged to `attack_logs` and exported to external files dir | Confirmed | `AttackLogStore.java:108-120,213-228` |
| `F-016` | **P1** | Auto-trust promotion after 3 `ALLOW`ed OTPs (`AUTO_TRUST_AFTER_SUCCESS_COUNT = 3`) is vulnerable to trust poisoning | Confirmed | `ShieldEngine.java:397-404` |
| `F-017` | **P2** | No DLT `-[STPG]` suffix stripping in `resolveServiceIdentity` | Confirmed | `ShieldEngine.java:904-925` |
| `F-018` | **P2** | `SmsNotificationSuppressor.cancelNotificationIdRange` brute-forces IDs `0..20` in our own `NotificationManager` | Confirmed | `SmsNotificationSuppressor.java:91-95` |
