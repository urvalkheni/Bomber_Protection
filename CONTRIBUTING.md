# Contributing to Bomber_Protection

Thank you for helping protect users against SMS bombing and OTP flood abuse!

## Engineering Principles

1. **Offline-First & Zero Network:** Never introduce `INTERNET` or network/Wi-Fi permissions in release builds.
2. **No Irreversible Message Loss:** Never permanently drop or delete a legitimate SMS/OTP without a recoverable quarantine or explicit user action.
3. **Safety in Testing:** Never generate real SMS floods or hit third-party OTP endpoints. Use synthetic unit tests, local replay, and emulators.
4. **Java 17 Primary Engine:** Keep the core detection engine in pure Java 17; introduce Kotlin only where Android lifecycle/UI benefits clearly justify it.

## Local Build & Verification

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest lintDebug
./tools/apk_verification/verify_permissions.sh app/build/outputs/apk/debug/app-debug.apk
```

## Pull Request Checklist

- Branch from the current integration baseline with a scoped branch name (`fix/...`, `feat/...`, `test/...`, `security/...`).
- Include unit/regression tests for any detection or delivery change.
- Verify `verify_permissions.sh` passes with zero network permissions.
