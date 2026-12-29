# Phase 20 — Disconnected and partial integrations

| Component | Baseline evidence | Follow-up |
| --- | --- | --- |
| `CampaignIncidentTracker` and `ProtectionIncidentDao` | Tracker has a test caller. No production decision path creates or updates incident rows. The fingerprint table is a separate live path. | Phase 22 |
| `AttackLogStore.enforceRetention` | No production call. Its query only targets incident records. Attack logs are capped by row count. | Phase 22 |
| `ReportingHelper` | No Activity invokes the helper. | Phase 22 |
| `BehavioralBaselineDao` | Registered with Room and migrations. No production baseline reader or writer uses it. | Phase 22 |
| `reconcilePendingDeliveries` | Reachable from MainActivity on resume. No receiver-only recovery entry found. | Phase 24 |
| `QuarantineCrypto` | No storage caller. Existing helper may fall back to plaintext on encryption failure. | Phase 23 |
| `MmsReceiver` | Manifest entry receives WAP push and logs receipt. No payload persistence or presentation. | Phase 29 |
| `TimeProvider` | No Android caller. Relative timing still uses wall-clock inputs through other APIs. | Phase 24 |
| ML experiment | Runs outside Android by design. | Phase 26 documents the boundary |
