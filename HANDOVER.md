## 2026-12-03 — CI consistency: bump historical schema workflow to Actions v5 and sync status

- Updated room-historical-schemas.yml to use actions/checkout@v5, setup-java@v5, setup-gradle@v5, and ./gradlew.
- Corrected PROJECT_STATUS to record that the official Gradle 8.13 Wrapper is present.
- Refreshed handoff docs to match live state after COSE negative self-check restore.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-03
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Confirm Android CI is green on `develop/agent-ready` after the full COSE negative self-check restore and Actions v5 updates. Continue protocol-review support (KATs, cross-binding, schema rejections) and storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready` should return green after the COSE restore and Actions v5 consistency updates. Both `verify` (unit tests + APK) and `storage-instrumentation` jobs are expected to pass. No production COSE, E2EE, or network transport is claimed.
