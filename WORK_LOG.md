## 2026-12-06 — Null, boolean, overlong-length, and empty-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NullBooleanOverlongAndEmptyMapSelfCheckTest` documenting that closed schemas must reject null simple values in place of timestamps, boolean encodings for role and algorithm fields, overlong CBOR length prefixes on key identifiers, empty maps for nested COSE_Key, and null for the unprotected header.
- Previous key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Key-id type, role float, and indefinite-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2KeyIdTypeRoleFloatAndIndefiniteArraySelfCheckTest` documenting that closed schemas must reject key identifiers encoded as integers instead of byte strings, roles encoded as floating-point values, protected headers encoded as text instead of byte strings, signatures encoded as text, maps with extra unexpected labels, and COSE_Sign1 objects using indefinite-length arrays.
- Previous missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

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

(Previous entries preserved.)
