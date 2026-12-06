## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

- Added pure-Kotlin self-checks in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` documenting that closed schemas must reject nested COSE_Key objects missing a y-coordinate, key types encoded as text instead of integer, COSE_Sign1 signatures shorter than 64 bytes, algorithm identifiers as positive integers, and payloads encoded as integers.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Wrong-curve, large-timestamp, and mutated-content-type self-checks

- Added pure-Kotlin self-checks in `CoseV2WrongCurveLargeTimestampAndMutatedContentTypeSelfCheckTest` documenting that closed schemas must reject wrong curve identifiers on nested COSE_Key, 64-bit oversized timestamps, missing x-coordinates, mutated content-type media-type strings, and non-empty unprotected headers.
- Previous content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Content-type as bstr and empty payload self-checks

- Added pure-Kotlin self-checks in `CoseV2ContentTypeAsBstrAndEmptyPayloadSelfCheckTest` documenting that closed schemas must reject protected content-type encoded as a byte string instead of text, and COSE_Sign1 objects whose payload is an empty byte string.
- Previous empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Empty content-type and wrong COSE tag self-checks

- Added pure-Kotlin self-checks in `CoseV2EmptyContentTypeAndWrongTagSelfCheckTest` documenting that closed schemas must reject COSE_Sign1 objects with an empty content-type text string and objects tagged with a tag number other than 18.
- Previous negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Negative timestamp and empty protected header self-checks

- Added pure-Kotlin self-checks in `CoseV2NegativeTimestampAndEmptyProtectedSelfCheckTest` documenting that closed schemas must reject negative timestamps (created-at or expiry) and COSE_Sign1 objects whose protected header is an empty byte string.
- Previous request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Request-id type and zero-component signature self-checks

- Added pure-Kotlin self-checks in `CoseV2RequestIdTypeAndZeroComponentSelfCheckTest` documenting that closed schemas must reject request-id encoded as bstr (instead of tstr), family-id or role encoded as integers, and ECDSA signatures with zero R or S components.
- Previous indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — CI fix: indefinite-nonce hex pattern in self-check

- Corrected definiteNonce/indefiniteNonce constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` so the indefinite-length substitution produces a distinct encoding and the unit-test assertion passes. Prior pattern was two hex digits short.
- Previous high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — High-S complement and trailing-byte self-checks

- Added pure-Kotlin self-checks in `CoseV2HighSComplementAndTrailingByteSelfCheckTest` documenting that closed schemas must reject COSE signatures whose S component is high (greater than the curve order half) and COSE_Sign1 objects that contain trailing bytes after the tagged array.
- Previous CI fix for hex-pattern mismatches, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — CI fix: self-check hex pattern mismatches

- Corrected preferred HEX constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` and `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` so that documented substitutions actually differ from preferred encodings. Prior patterns did not match, causing unit-test failures on the verify job.
- Previous overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

# FamilyMesh Handover

Last synchronized: 2026-12-06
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after missing-y-coordinate / wrong-kty / short-signature fixtures expected green. Prior wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern, high-S/trailing-byte, hex-pattern, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures confirmed green once patterns matched. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
