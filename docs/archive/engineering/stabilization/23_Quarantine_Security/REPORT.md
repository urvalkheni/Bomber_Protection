# Phase 23 — Quarantine and local data security

The branch `stabilization/phase-23-quarantine-security` starts from the merged Phase 22 baseline at `89d7604`. The worktree was isolated from the user's main checkout and used synthetic SMS fixtures.

## Storage and recovery

| Area | Change and verification |
| --- | --- |
| Quarantine | Filtered bodies are stored as versioned ciphertext. AES-256-GCM uses Android Keystore and provider-generated IVs. Authentication binds each body to its record type, sender and timestamp. [Android Keystore key parameters](https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder) |
| Pending delivery | The journal encrypts pending bodies and clears them when the record reaches a terminal state. Recovery keeps rows pending if decryption is unavailable. |
| Suppression | A transaction stores the recoverable filtered message and finalizes its journal row before notification suppression. If the transaction fails, delivery attempts the system inbox. If both secure journaling and inbox storage fail, the app can show a generic alert when notifications are enabled. |
| Upgrade | Room 7 → 8 encrypts the legacy log and pending journal bodies, clears old journal body fingerprints, and clears completed journal bodies. Tests check rollback with a simulated Keystore failure and retry after restoration. The Room 6 → 8 test checks an older upgrade path and confirms preserved rows. |
| Display and sharing | Private log details use a secure window. CSV and JSON contain metadata only and are shared through an explicitly selected Android share target. Backup exclusions cover Shield's files and SQLite sidecars. |
| Erase | Settings cancels retention work, deletes the app database and sidecars, retires the app's Keystore key after successful database deletion, and clears preferences, exports, protection caches and Shield notifications. System inbox data and previously shared copies remain under their respective apps' control. |

## Verification

- With JDK 17 and Android SDK 34, Gradle ran `:shield-core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest`.
- 36 JVM and 28 Robolectric tests passed. The Robolectric suite uses an injected JVM AES key and covers ciphertext inspection, context authentication, failed migration rollback, recovery after temporary key loss, fail-open delivery, a privacy-preserving alert when both storage paths fail, metadata-only export, and local erasure.
- The normal debug APK passed the repository permission check. The app declares no internet permission.
- Three instrumentation tests passed on an authorized Android 16 phone (API 36). They verified Android Keystore AES-GCM round trips and authentication, encryption of legacy Room rows during migration, and removal of the app database and key on erase. The APKs were isolated under a disposable package ID and removed afterward. The default messaging app was not modified and no SMS were sent.
- The merge baseline already reports four telephony compatibility lint findings under the existing non-fatal configuration. No networking permission is needed for this change.

## Limits

Logical erasure does not guarantee physical overwrite of old flash blocks. If a Keystore key is permanently unavailable, previously encrypted rows cannot be restored. OEM-specific delivery queue behavior and carrier SMS delivery remain Phase 24 and device-qualification items.
