## 2026-12-08 — Nested-y-as-indefinite-integer, unprotected-as-indefinite-text, content-type-as-indefinite-array, version-as-indefinite-map, signature-as-indefinite-array, and family-id-as-indefinite-bstr self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteIntegerUnprotectedAsIndefiniteTextAndContentTypeAsIndefiniteArraySelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length integers, unprotected headers encoded as indefinite-length text, content types encoded as indefinite-length arrays, versions encoded as indefinite-length maps, signatures encoded as indefinite-length arrays, and family identifiers encoded as indefinite-length byte strings.
- Fixed a prior self-check mutation in `CoseV2NestedCrvAsIndefiniteTextUnprotectedAsIndefiniteMapAndContentTypeAsIndefiniteBstrSelfCheckTest` so the nested-crv-as-indefinite-text fixture actually produces a different encoding.
- Previous nested-x-as-indefinite-integer / unprotected-as-indefinite-array / content-type-as-indefinite-map, nested-kty-as-indefinite-text / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-y-as-indefinite-integer / unprotected-as-indefinite-text / content-type-as-indefinite-array fixtures and nested-crv mutation fix expected green. Prior nested-x-as-indefinite-integer / unprotected-as-indefinite-array / content-type-as-indefinite-map and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
