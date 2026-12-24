# ADR 0003: Default SMS Role (`ROLE_SMS`) vs. Companion Notification Mode

- **Status:** Accepted (Target Dual-Mode Architecture)
- **Date:** 2026-12-24

## Context
On Android, reliable interception and suppression of incoming SMS (`SMS_DELIVER_ACTION` + `abortBroadcast()`) requires holding `RoleManager.ROLE_SMS` (Default SMS App). However, many users prefer to keep Google Messages or their OEM SMS app as default.

## Decision
- **Primary Mode (Full Protection):** Hold `ROLE_SMS`, persist `ALLOW`ed SMS into `Telephony.Sms.Inbox`, and support quarantine/restore.
- **Future Companion Mode (Phase 13):** Offer a non-default-SMS `NotificationListenerService` mode with reduced fidelity (and Android 15+ redacted-notification fallback) for users who keep their existing SMS app.

## Consequences
- Phase 03 must fix `ALLOW`ed SMS inbox persistence and scoped notification handling before `ROLE_SMS` is safe for daily-driver use.
