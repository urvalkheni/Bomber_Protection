# ADR 0001: Preserve Java 17 as Primary Detection Engine Language

- **Status:** Accepted
- **Date:** 2026-12-24

## Context
`ShieldEngine.java` (1,240 lines) implements sliding windows, SHA-256 template hashing, Shannon entropy, and OTP selection in Java 17.

## Decision
Keep Java 17 as the primary language for the core detection engine (`shield-core` / `ShieldEngine`). Introduce Kotlin only for Android lifecycle/UI/service adapters where it provides clear engineering value, and Python for offline research/benchmarks. Do not introduce Rust/C++/JNI without benchmark-proven necessity.

## Consequences
- Zero JNI/NDK build complexity.
- Pure-Java `shield-core` can run directly on JVM in CI without an Android emulator.
