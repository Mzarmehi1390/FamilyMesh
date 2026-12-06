## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` documenting that closed schemas must reject nested COSE_Key objects missing a y-coordinate, key types encoded as text instead of integer, COSE_Sign1 signatures shorter than the required 64 bytes, algorithm identifiers as positive integers, and payloads encoded as integers.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Wrong-curve, large-timestamp, and mutated-content-type self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2WrongCurveLargeTimestampAndMutatedContentTypeSelfCheckTest` documenting that closed schemas must reject wrong curve identifiers on nested COSE_Key, 64-bit oversized timestamps, missing x-coordinates, mutated content-type media-type strings, and non-empty unprotected headers.
- Previous content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Content-type as bstr and empty payload self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2ContentTypeAsBstrAndEmptyPayloadSelfCheckTest` documenting that closed schemas must reject protected content-type encoded as a byte string instead of text, and COSE_Sign1 objects whose payload is an empty byte string.
- Previous empty content-type / wrong tag, negative timestamp / empty protected, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Empty content-type and wrong COSE tag self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2EmptyContentTypeAndWrongTagSelfCheckTest` documenting that closed schemas must reject COSE_Sign1 objects with an empty content-type text string and objects tagged with a tag number other than 18.
- Previous negative timestamp / empty protected, request-id type / zero-component, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Negative timestamp and empty protected header self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NegativeTimestampAndEmptyProtectedSelfCheckTest` documenting that closed schemas must reject negative timestamps (created-at or expiry) and COSE_Sign1 objects whose protected header is an empty byte string.
- Previous request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Request-id type and zero-component signature self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2RequestIdTypeAndZeroComponentSelfCheckTest` documenting that closed schemas must reject request-id encoded as bstr (instead of tstr), family-id or role encoded as integers, and ECDSA signatures with zero R or S components.
- Previous indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — CI fix: indefinite-nonce hex pattern in self-check

### Observation / Action

- Corrected the definiteNonce and indefiniteNonce constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` so that the documented indefinite-length byte-string substitution actually differs from the preferred HEX. The prior definiteNonce was two hex digits short and did not match the constant, causing the inequality assertion to fail.
- Previous high-S/trailing-byte fixtures, hex-pattern fixes, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Android CI verify job expected green. Protocol-review fixtures remain documentation-only.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — High-S complement and trailing-byte self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2HighSComplementAndTrailingByteSelfCheckTest` documenting that closed schemas must reject COSE signatures whose S component is high (greater than the curve order half) and COSE_Sign1 objects that contain trailing bytes after the tagged array.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — CI fix: self-check hex pattern mismatches

### Observation / Action

- Fixed preferred HEX constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` and `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` so that the documented substitutions (indefinite strings, simple values, zero timestamps, timestamp order) actually differ from the preferred encodings. Prior constants did not contain the exact substrings, causing inequality assertions to fail and unit tests to go red.
- No other changes. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Android CI verify job expected green again. Protocol-review fixtures remain documentation-only.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
