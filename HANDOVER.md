## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

- Added pure-Kotlin self-checks in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as byte strings, request identifiers encoded as arrays, nonces encoded as indefinite-length byte strings, timestamps using indefinite-length integer encodings, protected headers encoded as arrays, and signatures encoded as indefinite-length byte strings.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Indefinite-text, simple-value, and overlong-integer self-checks

- Added pure-Kotlin self-checks in `CoseV2IndefiniteTextSimpleValueAndOverlongIntegerSelfCheckTest` documenting that closed schemas must reject family identifiers encoded with indefinite-length text strings, outcomes encoded as the simple value true, timestamps using overlong integer encodings, roles encoded as the simple value false, protected headers encoded as indefinite-length byte strings, and signatures encoded as the simple value null.
- Previous nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Fix family-id encoding sequences in nonce-as-float and family-id-as-bstr self-checks

- Corrected the hex sequences used for family-id type-mismatch fixtures in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` and `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` so that the replacements actually produce a different encoding. The actual family-id text encoding in the fixture is 63666d31.
- Also adjusted the nested-key-as-array fixture. These changes resolve the unit-test failures that made recent Android CI verify jobs red.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nonce-as-float, family-id-as-array, and role-as-null self-checks

- Added pure-Kotlin self-checks in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` documenting that closed schemas must reject nonces encoded as floating-point values, family identifiers encoded as arrays instead of text, roles encoded as null, timestamps encoded as arrays, protected headers encoded as floats, and signatures encoded as maps.
- Previous family-id-as-bstr / outcome-as-float / nested-key-as-array, role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Family-id-as-bstr, outcome-as-float, and nested-key-as-array self-checks

- Added pure-Kotlin self-checks in `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` documenting that closed schemas must reject family identifiers encoded as byte strings instead of text, outcomes encoded as floating-point values, nested public keys encoded as arrays instead of maps, content-type headers encoded as integers, protected headers encoded as null, and signatures of zero length.
- Previous role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Role-as-bstr, timestamp-as-text, and null-payload self-checks

- Added pure-Kotlin self-checks in `CoseV2RoleAsBstrTimestampAsTextAndNullPayloadSelfCheckTest` documenting that closed schemas must reject roles encoded as byte strings instead of text, timestamps encoded as text strings, nested public-key coordinates encoded as text, COSE_Sign1 payloads or signatures encoded as null, and key identifiers of incorrect length.
- Previous key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Key-id type, role float, and indefinite-array self-checks

- Added pure-Kotlin self-checks in `CoseV2KeyIdTypeRoleFloatAndIndefiniteArraySelfCheckTest` documenting that closed schemas must reject key identifiers encoded as integers instead of byte strings, roles encoded as floating-point values, protected headers encoded as text instead of byte strings, signatures encoded as text, maps with extra unexpected labels, and COSE_Sign1 objects using indefinite-length arrays.
- Previous missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

- Added pure-Kotlin self-checks in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` documenting that closed schemas must reject nested COSE_Key objects missing a y-coordinate, key types encoded as text instead of integer, COSE_Sign1 signatures shorter than 64 bytes, algorithm identifiers as positive integers, and payloads encoded as integers.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after version-as-bstr / request-id-as-array / nonce-as-indefinite fixtures expected green. Prior indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern, high-S/trailing-byte, hex-pattern, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
