## 2026-12-03 — Fix red verify job: COSE empty key-id / exact-decision mutations

- Root cause of failing `CoseV2SketchNegativeSelfCheckTest.applicantAcceptanceRejectsEmptyKeyId`: truncated 32-byte key-id hex in `.replace(...)` (62 hex digits vs 64), so mutation was a no-op and `assertThrows` saw no exception.
- Corrected label-3 empty key-id needle to the exact fixture bytes from `APPLICANT_ACCEPTANCE_HEX`.
- Retargeted `applicantAcceptanceRejectsEmptyExactOwnerDecision` to label 4 (exact owner decision digest) with matching fixture bytes.
- Local verification: `:core:identity:testDebugUnitTest` and `:core:common:testDebugUnitTest` green (including all 46 COSE negative self-check cases).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-03
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Merge the COSE negative self-check mutation fix so Android CI verify is green on `develop/agent-ready`. Then continue protocol-review support (KATs, cross-binding, schema rejections) and storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready` should return green after the COSE empty key-id / exact-decision mutation fix. Both `verify` (unit tests + APK) and `storage-instrumentation` jobs are expected to pass. No production COSE, E2EE, or network transport is claimed.
