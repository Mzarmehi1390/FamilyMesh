## 2026-12-07 — Nested-y-as-indefinite-bstr, unprotected-as-false, algorithm-as-indefinite-integer, signature-as-null, outcome-as-indefinite-integer, and family-id-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteBstrUnprotectedAsFalseAndAlgorithmAsIndefiniteIntegerSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length byte strings, unprotected headers encoded as the simple value false, algorithms encoded as indefinite-length integers, signatures encoded as null, outcomes encoded as indefinite-length integers, and family identifiers encoded as indefinite-length maps.
- Previous nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nested-x-as-indefinite-bstr, unprotected-as-null, content-type-as-indefinite-text, signature-as-false, version-as-indefinite-text, and request-id-as-indefinite-bstr self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteBstrUnprotectedAsNullAndContentTypeAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length byte strings, unprotected headers encoded as null, content-types encoded as indefinite-length text, signatures encoded as the simple value false, protocol versions encoded as indefinite-length text, and request identifiers encoded as indefinite-length byte strings.
- Previous nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, request-id-as-indefinite-text / family-id-as-map / nested-y-as-null, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nonce-as-map, role-as-indefinite-bstr, algorithm-as-null, key-id-as-indefinite-text, content-type-as-false, and version-as-indefinite-integer self-checks

- Added pure-Kotlin self-checks in `CoseV2NonceAsMapRoleAsIndefiniteBstrAndAlgorithmAsNullSelfCheckTest` documenting that closed schemas must reject nonces encoded as maps, roles encoded as indefinite-length byte strings, algorithms encoded as null, key identifiers encoded as indefinite-length text, content-types encoded as the simple value false, and protocol versions encoded as indefinite-length integers.
- Previous request-id-as-indefinite-text / family-id-as-map / nested-y-as-null, request-id-as-float / family-id-as-indefinite-bstr / nested-x-as-null, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Request-id-as-indefinite-text, family-id-as-map, nested-y-as-null, protected-as-false, outcome-as-map, and timestamp-as-bstr self-checks

- Added pure-Kotlin self-checks in `CoseV2RequestIdAsIndefiniteTextFamilyIdAsMapAndNestedYAsNullSelfCheckTest` documenting that closed schemas must reject request identifiers encoded as indefinite-length text strings, family identifiers encoded as maps, nested y-coordinates encoded as null, protected headers encoded as the simple value false, outcomes encoded as maps, and timestamps encoded as byte strings.
- Previous request-id-as-float / family-id-as-indefinite-bstr / nested-x-as-null, nested-kty-as-float / unprotected-as-true / role-as-indefinite-map, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Request-id-as-float, family-id-as-indefinite-bstr, nested-x-as-null, protected-as-true, outcome-as-array, and timestamp-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2RequestIdAsFloatFamilyIdAsIndefiniteBstrAndNestedXAsNullSelfCheckTest` documenting that closed schemas must reject request identifiers encoded as floating-point values, family identifiers encoded as indefinite-length byte strings, nested x-coordinates encoded as null, protected headers encoded as the simple value true, outcomes encoded as arrays, and timestamps encoded as indefinite-length maps.
- Previous nested-kty-as-float / unprotected-as-true / role-as-indefinite-map, nonce-as-array / family-id-as-null / nested-crv-as-text, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nested-kty-as-float, unprotected-as-true, role-as-indefinite-map, nonce-as-null, outcome-as-null, and algorithm-as-array self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsFloatUnprotectedAsTrueAndRoleAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested key types encoded as floating-point values, unprotected headers encoded as the simple value true, roles encoded as indefinite-length maps, nonces encoded as null, outcomes encoded as null, and algorithms encoded as arrays.
- Previous nonce-as-array / family-id-as-null / nested-crv-as-text, key-id-as-float / content-type-as-float / version-as-null, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer fixtures expected green. Prior nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
