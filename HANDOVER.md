## 2026-12-07 — Nested-crv-as-indefinite-integer, unprotected-as-integer, algorithm-as-bstr, signature-as-indefinite-text, outcome-as-bstr, and family-id-as-integer self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteIntegerUnprotectedAsIntegerAndAlgorithmAsBstrSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length integers, unprotected headers encoded as integers, algorithms encoded as byte strings, signatures encoded as indefinite-length text, outcomes encoded as byte strings, and family identifiers encoded as integers.
- Previous nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nested-y-as-indefinite-bstr, unprotected-as-false, algorithm-as-indefinite-integer, signature-as-null, outcome-as-indefinite-integer, and family-id-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteBstrUnprotectedAsFalseAndAlgorithmAsIndefiniteIntegerSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length byte strings, unprotected headers encoded as the simple value false, algorithms encoded as indefinite-length integers, signatures encoded as null, outcomes encoded as indefinite-length integers, and family identifiers encoded as indefinite-length maps.
- Previous nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

# FamilyMesh Handover

Last synchronized: 2026-12-07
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-crv-as-indefinite-integer / unprotected-as-integer / algorithm-as-bstr fixtures expected green. Prior nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
