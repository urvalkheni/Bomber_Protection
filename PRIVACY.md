# Privacy Policy (`Bomber_Protection` / SMS Shield)

**Effective Date:** 2026-12-24

## 1. Zero Data Collection / Zero Network Access
`Bomber_Protection` is an **offline-first** Android application. It declares **no `INTERNET` permission** and cannot transmit your SMS messages, contacts, logs, or device identifiers over any network.

## 2. Data Stored Locally on Device
- **SMS Decision & Quarantine Logs (`shield.db`):** Stores sender ID, message body (for quarantine review and restoration), decision (`ALLOW`, `SILENCED`, `QUARANTINED`, `BLOCKED`), reason, cluster, template hash, and campaign ID.
- **Cluster Reputation & Campaign Fingerprints (`shield.db`):** Aggregate counts per sender cluster and campaign ID.
- **Settings (`shield_settings`):** Whitelist entries, learned trusted senders, shield/contacts-only toggles, and temporary `Expect OTP` windows.

## 3. User Control & Erasure
- Users can review, restore, or export logs locally (CSV/JSON) and manage whitelists at any time.
- Uninstalling the app or clearing app storage permanently deletes all locally stored databases and preferences.
