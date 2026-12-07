## 2026-12-07 — Key-id-as-float, content-type-as-float, version-as-null, request-id-as-float, family-id-as-float, and signature-as-indefinite-map self-checks

- Added pure-Kotlin self-checks in `CoseV2KeyIdAsFloatContentTypeAsFloatAndVersionAsNullSelfCheckTest` documenting that closed schemas must reject key identifiers encoded as floating-point values, content types encoded as floating-point values, protocol versions encoded as the simple value null, request identifiers encoded as floating-point values, family identifiers encoded as floating-point values, and signatures encoded as indefinite-length maps.
- Previous timestamp-as-float / role-as-array / outcome-as-text, family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Timestamp-as-float, role-as-array, outcome-as-text, nested-key-as-text, nonce-as-text, and algorithm-as-text self-checks

- Added pure-Kotlin self-checks in `CoseV2TimestampAsFloatRoleAsArrayAndNestedKeyAsTextSelfCheckTest` documenting that closed schemas must reject timestamps encoded as floating-point values, roles encoded as arrays, outcomes encoded as text strings, nested public keys encoded as text strings, nonces encoded as text strings, and algorithms encoded as text strings.
- Previous family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, version-as-float / request-id-as-integer / role-as-indefinite-text, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Family-id-as-indefinite-text, outcome-as-negative, nested-y-as-text, extra-label, signature-as-float, and algorithm-as-float self-checks

- Added pure-Kotlin self-checks in `CoseV2FamilyIdAsIndefiniteTextOutcomeAsNegativeAndNestedYAsTextSelfCheckTest` documenting that closed schemas must reject family identifiers encoded as indefinite-length text, outcomes encoded as negative integers, nested public-key y-coordinates encoded as text strings, extra top-level labels in the payload map, signatures encoded as floating-point values, and algorithms encoded as floating-point values.
- Previous version-as-float / request-id-as-integer / role-as-indefinite-text, version-as-bstr / request-id-as-array / nonce-as-indefinite, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after key-id-as-float / content-type-as-float / version-as-null fixtures expected green. Prior timestamp-as-float / role-as-array / outcome-as-text, family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
