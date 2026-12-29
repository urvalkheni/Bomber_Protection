# Phase 20 — Security and reliability gaps

| Priority | Evidence | Follow-up |
| --- | --- | --- |
| P0 | The fail-open method in SmsDeliveryCoordinator references nonexistent local decision metadata. | Phase 21 restores the unevaluated delivery path. |
| P0 | AttackLogStore and the delivery journal persist message bodies in Room without the encryption helper. | Phase 23 audits all copies and verifies migration, reads, restore, and recovery. |
| P0 | The inbox writer conflates duplicates with insertion failure. Normal delivery and journal replay can mark failed insert attempts complete. | Phase 24 adds explicit outcomes and provider failure regression coverage. |
| P0 | Suppression marks the journal before best-effort quarantine logging. A storage failure can leave no recoverable copy in the quarantine UI. | Phases 23–24 coordinate suppression with successful recovery storage. |
| P1 | Receiver overflow invokes database and provider work on the submitting thread. The shared IO executor has an unbounded default queue. | Phases 24 and 27 exercise receiver deadlines and resource bounds. |
| P1 | The deduplication window uses sender and body without subscription context. There is no lower bound on the timestamp difference for cached entries. | Phase 24 checks separate deliveries, subscriptions, and clock changes. |
| P1 | Settings erasure clears durable records but does not reset live engine, listener, or writer state. | Phase 23 verifies cleanup and concurrent re-population behavior. |
| P1 | An unsigned release can be assembled without a signing environment. The manual workflow does not pass the strict verification flag. | Phase 32 qualifies an explicitly signed artifact and verifies its permissions. |

The baseline has manifest permissions on SMS/MMS delivery and service entry points, private export paths, explicit backup exclusions and immutable notification PendingIntents. The Android merge, package, backup and on-device storage behavior require runtime evidence.
