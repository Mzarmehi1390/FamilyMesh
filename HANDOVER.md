## 2026-12-07 — Version-as-float, request-id-as-integer, and role-as-indefinite-text self-checks

- Added pure-Kotlin self-checks in `CoseV2VersionAsFloatRequestIdAsIntegerAndRoleAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as floating-point values, request identifiers encoded as integers, roles encoded as indefinite-length text strings, nested public-key x-coordinates encoded as floating-point values, unprotected headers encoded as indefinite-length maps, and signature components encoded as negative integers.
- Previous version-as-bstr / request-id-as-array / nonce-as-indefinite, indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

- Added pure-Kotlin self-checks in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as byte strings, request identifiers encoded as arrays, nonces encoded as indefinite-length byte strings, timestamps using indefinite-length integer encodings, protected headers encoded as arrays, and signatures encoded as indefinite-length byte strings.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after version-as-float / request-id-as-integer / role-as-indefinite-text fixtures expected green. Prior version-as-bstr / request-id-as-array / nonce-as-indefinite, indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern, high-S/trailing-byte, hex-pattern, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
