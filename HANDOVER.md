## 2026-12-08 — Nested-x-as-indefinite-integer, unprotected-as-indefinite-array, content-type-as-indefinite-map, version-as-indefinite-bstr, signature-as-indefinite-text, and family-id-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteIntegerUnprotectedAsIndefiniteArrayAndContentTypeAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length integers, unprotected headers encoded as indefinite-length arrays, content types encoded as indefinite-length maps, versions encoded as indefinite-length byte strings, signatures encoded as indefinite-length text, and family identifiers encoded as indefinite-length maps.
- Previous nested-kty-as-indefinite-text / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, nested-crv-as-indefinite-text / unprotected-as-indefinite-map / content-type-as-indefinite-bstr, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-08 — Nested-kty-as-indefinite-text, unprotected-as-indefinite-integer, algorithm-as-indefinite-array, signature-as-indefinite-map, outcome-as-indefinite-integer, and request-id-as-indefinite-text self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsIndefiniteTextUnprotectedAsIndefiniteIntegerAndAlgorithmAsIndefiniteArraySelfCheckTest` documenting that closed schemas must reject nested key types encoded as indefinite-length text, unprotected headers encoded as indefinite-length integers, algorithms encoded as indefinite-length arrays, signatures encoded as indefinite-length maps, outcomes encoded as indefinite-length integers, and request identifiers encoded as indefinite-length text.
- Previous nested-crv-as-indefinite-text / unprotected-as-indefinite-map / content-type-as-indefinite-bstr, nested-y-as-indefinite-map / unprotected-as-indefinite-bstr / algorithm-as-indefinite-bstr, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-08 — Nested-crv-as-indefinite-text, unprotected-as-indefinite-map, content-type-as-indefinite-bstr, version-as-indefinite-array, signature-as-indefinite-integer, and family-id-as-indefinite-text self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteTextUnprotectedAsIndefiniteMapAndContentTypeAsIndefiniteBstrSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length text, unprotected headers encoded as indefinite-length maps, content types encoded as indefinite-length byte strings, versions encoded as indefinite-length arrays, signatures encoded as indefinite-length integers, and family identifiers encoded as indefinite-length text.
- Previous nested-y-as-indefinite-map / unprotected-as-indefinite-bstr / algorithm-as-indefinite-bstr, nested-x-as-indefinite-map / unprotected-as-indefinite-text / algorithm-as-indefinite-text, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-08 — Nested-y-as-indefinite-map, unprotected-as-indefinite-bstr, algorithm-as-indefinite-bstr, signature-as-indefinite-text, outcome-as-indefinite-bstr, and request-id-as-indefinite-array self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteMapUnprotectedAsIndefiniteBstrAndAlgorithmAsIndefiniteBstrSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length maps, unprotected headers encoded as indefinite-length byte strings, algorithms encoded as indefinite-length byte strings, signatures encoded as indefinite-length text, outcomes encoded as indefinite-length byte strings, and request identifiers encoded as indefinite-length arrays.
- Previous nested-x-as-indefinite-map / unprotected-as-indefinite-text / algorithm-as-indefinite-text, nested-crv-as-indefinite-map / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-08 — Nested-x-as-indefinite-map, unprotected-as-indefinite-text, algorithm-as-indefinite-text, signature-as-indefinite-map, outcome-as-indefinite-array, and request-id-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteMapUnprotectedAsIndefiniteTextAndAlgorithmAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length maps, unprotected headers encoded as indefinite-length text, algorithms encoded as indefinite-length text, signatures encoded as indefinite-length maps, outcomes encoded as indefinite-length arrays, and request identifiers encoded as indefinite-length maps.
- Previous nested-crv-as-indefinite-map / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, nested-kty-as-indefinite-integer / unprotected-as-indefinite-array / algorithm-as-indefinite-map, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-x-as-indefinite-integer / unprotected-as-indefinite-array / content-type-as-indefinite-map fixtures expected green. Prior nested-kty-as-indefinite-text / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, nested-crv-as-indefinite-text / unprotected-as-indefinite-map / content-type-as-indefinite-bstr, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
