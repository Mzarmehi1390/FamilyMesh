## 2026-12-08 — Nested-crv-as-indefinite-array, unprotected-as-indefinite-array, content-type-as-indefinite-integer, version-as-indefinite-bstr, signature-as-indefinite-integer, and family-id-as-indefinite-array self-checks

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteArrayUnprotectedAsIndefiniteArrayAndContentTypeAsIndefiniteIntegerSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length arrays, unprotected headers encoded as indefinite-length arrays, content types encoded as indefinite-length integers, versions encoded as indefinite-length byte strings, signatures encoded as indefinite-length integers, and family identifiers encoded as indefinite-length arrays.
- Previous nested-crv-as-indefinite-bstr / algorithm-as-indefinite-map / outcome-as-indefinite-array, nested-kty-as-indefinite-map / unprotected-as-indefinite-false / content-type-as-indefinite-integer, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nested-crv-as-indefinite-array / unprotected-as-indefinite-array / content-type-as-indefinite-integer fixtures expected green. Prior nested-crv-as-indefinite-bstr / algorithm-as-indefinite-map / outcome-as-indefinite-array and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
