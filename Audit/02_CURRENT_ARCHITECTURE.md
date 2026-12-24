# 02 — Current Architecture & Lifecycle Trace

## 1. Incoming SMS Lifecycle (`SmsReceiver.onReceive`)

1. Android delivers `Telephony.Sms.Intents.SMS_DELIVER_ACTION` to `SmsReceiver` (requires `ROLE_SMS`).
2. `SmsReceiver` concatenates `getDisplayMessageBody()` across PDUs (single broadcast only; no cross-broadcast multipart reassembly) and derives `simContext` (`slot_<n>`, `sub_<n>`, or `sim_unknown`).
3. Calls `ShieldEngine.evaluate(context, sender, body, simContext, System.currentTimeMillis())` **synchronously on the main thread**.
4. **If `decision.shouldSuppressDelivery()` (`BLOCKED`, `SILENCED`, `QUARANTINED`):**
   - Calls `abortBroadcast()` and `setResultCode(Activity.RESULT_CANCELED)`.
   - Calls `SmsNotificationSuppressor.suppress(context)` (cancels IDs `0..20`, `100, 101, 1000, 1001, 9999` and downgrades matching local channels).
   - Inserts into Room via `AttackLogStore.addLog(...)` (capped at `MAX_LOG_ITEMS = 200`).
   - If body matches `\b\d{4,8}\b`, posts aggregated notification via `OtpFilterNotifier.notifyFilteredOtp(context)`.
5. **If `ALLOW`:**
   - Calls `AttackLogStore.addLog(...)` and returns.
   - **Gap:** Does **not** insert the SMS into `Telephony.Sms.Inbox` (`content://sms/inbox`) and does **not** post an incoming SMS notification.

## 2. Decision Engine (`ShieldEngine.java`)

### 2.1 Sliding Windows & Signals
- **Windows:** `WINDOW_60S_MS` (60s), `WINDOW_120S_MS` (120s), `OTP_SELECTION_WINDOW_MS` (120s).
- **Escalation Thresholds (`deriveEscalation`):**
  - `SUSPICIOUS`: `global60 >= 6` or `riskScore >= 4`
  - `ATTACK`: `global120 >= 10` or `cluster120 >= 7` or `riskScore >= 7` (with `attackCooldownMs`, default `180s`)
  - `LOCKDOWN`: `global120 >= 15` or `cluster120 >= 10` or `riskScore >= 10` (persists `lockdownUntilMs` for `5 min` default)
  - `campaignLockMode`: `hasOtpToken && totalEvents >= 7 && entropyRatio > 0.70d` → forces `ATTACK` + `panicMode`.
- **Template Hashing (`messageHash`):** Lowercases body, strips `\d`, collapses `\s+`, computes SHA-256 first 8 bytes → `otp_template_<16hex>`.
- **OTP Selection (`evaluateOtpDecision`):**
  - Groups by `simContext::serviceIdentity::messageHash`.
  - Picks primary OTP (`otp_primary_selected`).
  - Allows late override (`PRIMARY_OTP_UPGRADE_MARGIN = 15`) and deletes prior primary OTP from `Telephony.Sms.Inbox` (`removePriorPrimaryOtpFromInbox`).
  - `Expect OTP` window (`120s` default, max `2` messages) grants `+35` trust and allows resends from same sender or upgrades.
- **OEM Override:** On Xiaomi/Redmi/POCO (`isMiuiHyperOsDevice()`), `BLOCKED` is rewritten to `QUARANTINED` (`miui_pipeline_resilience`).
- **Auto-Trust:** `3` `ALLOW`ed OTPs from an unknown sender promote it to `learned_trusted_senders`.
