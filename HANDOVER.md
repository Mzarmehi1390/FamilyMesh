## 2026-12-08 — Nested-kty-as-indefinite-integer, unprotected-as-indefinite-array, algorithm-as-indefinite-map, signature-as-indefinite-array, outcome-as-indefinite-text, and family-id-as-indefinite-array self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsIndefiniteIntegerUnprotectedAsIndefiniteArrayAndAlgorithmAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested key types encoded as indefinite-length integers, unprotected headers encoded as indefinite-length arrays, algorithms encoded as indefinite-length maps, signatures encoded as indefinite-length arrays, outcomes encoded as indefinite-length text, and family identifiers encoded as indefinite-length arrays.
- Previous nested-crv-as-indefinite-integer (hex fixed), nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-08 — Fix nested-crv-as-indefinite-integer self-check hex replacement

- Corrected the hex substring in `CoseV2NestedCrvAsIndefiniteIntegerUnprotectedAsIntegerAndAlgorithmAsBstrSelfCheckTest` so the nested curve identifier mutation actually changes the encoding (`"0201"` → `"021f"`). Previous nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

# FamilyMesh Handover

Last synchronized: 2026-12-08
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-kty-as-indefinite-integer / unprotected-as-indefinite-array / algorithm-as-indefinite-map fixtures expected green. Prior nested-crv-as-indefinite-integer hex fix, nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
