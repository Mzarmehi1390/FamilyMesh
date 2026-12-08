## 2026-12-09 — Hex-pattern fixes for nested-crv-as-indefinite-array and nested-crv-as-indefinite-bstr self-checks

- Corrected replace patterns in `CoseV2NestedCrvAsIndefiniteArrayUnprotectedAsIndefiniteArrayAndContentTypeAsIndefiniteIntegerSelfCheckTest` ("0101" → "0201") and `CoseV2NestedCrvAsIndefiniteBstrAlgorithmAsIndefiniteMapAndOutcomeAsIndefiniteArraySelfCheckTest` so the assertions observe a real encoding difference against the existing payload constants.
- Previous nested-y-as-indefinite-array and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

# FamilyMesh Handover

Last synchronized: 2026-12-09
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches) and any remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after hex-pattern fixes for nested-crv indefinite fixtures expected green. Prior nested-y-as-indefinite-array / unprotected-as-indefinite-integer / content-type-as-indefinite-map fixtures remain. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
