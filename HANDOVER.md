## 2026-12-03 — Restore full COSE sketch negative self-check and fix oversize-role fixture

- Restored the complete 654-line pure-Kotlin `CoseV2SketchNegativeSelfCheckTest` (from historical 108bc8d) that had been truncated/placeholder, which was causing the Android CI verify job to fail compilation.
- Fixed the oversize-role fixture from invalid Kotlin `"41" * 17` to valid `"41".repeat(17)`.
- Cleared the red verify job; storage-instrumentation remained green. No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-03
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Confirm Android CI is green on `develop/agent-ready` after the full COSE negative self-check restore. Continue protocol-review support (KATs, cross-binding, schema rejections) and storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready` should return green after this restore. Both `verify` (unit tests + APK) and `storage-instrumentation` jobs are expected to pass. No production COSE, E2EE, or network transport is claimed.
## 2026-12-03 — Add official Gradle 8.13 Wrapper

- Checked in the official Gradle 8.13 POSIX/Windows wrapper (gradlew, gradlew.bat, wrapper jar and properties with pinned distribution URL and SHA-256).
- Matches the wrapper previously validated in PR #2. No build logic change. Room remains v7.


## 2026-12-03 — Add Gradle 8.13 Wrapper and restore/update CI workflow

- Checked in the official Gradle 8.13 Wrapper (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256).
- Restored the full android-ci.yml (was placeholder), bumped actions/checkout, setup-java, and setup-gradle to v5, switched all invocations to ./gradlew, and added develop/agent-ready to triggers.
- Expected to keep both verify and storage-instrumentation green. No runtime or schema change. Room remains v7.
