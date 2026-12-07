## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as byte strings, request identifiers encoded as arrays, nonces encoded as indefinite-length byte strings, timestamps using indefinite-length integer encodings, protected headers encoded as arrays, and signatures encoded as indefinite-length byte strings.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Indefinite-text, simple-value, and overlong-integer self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2IndefiniteTextSimpleValueAndOverlongIntegerSelfCheckTest` documenting that closed schemas must reject family identifiers encoded with indefinite-length text strings, outcomes encoded as the simple value true, timestamps using overlong integer encodings, roles encoded as the simple value false, protected headers encoded as indefinite-length byte strings, and signatures encoded as the simple value null.
- Previous nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Fix family-id encoding sequences in nonce-as-float and family-id-as-bstr self-checks

### Observation / Action

- Corrected the hex sequences used for family-id type-mismatch fixtures in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` and `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` so that the replacements actually produce a different encoding. The actual family-id text encoding in the fixture is 63666d31 (text of length 3), not the previously assumed 43666d31.
- Also adjusted the nested-key-as-array fixture to replace a present map major. These changes resolve the unit-test failures that made recent Android CI verify jobs red.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Unit tests for the affected self-check classes now pass. Android CI verify job expected green again. Protocol-review fixtures remain documentation-only.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Nonce-as-float, family-id-as-array, and role-as-null self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` documenting that closed schemas must reject nonces encoded as floating-point values, family identifiers encoded as arrays instead of text, roles encoded as null, timestamps encoded as arrays, protected headers encoded as floats, and signatures encoded as maps.
- Previous family-id-as-bstr / outcome-as-float / nested-key-as-array, role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Family-id-as-bstr, outcome-as-float, and nested-key-as-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` documenting that closed schemas must reject family identifiers encoded as byte strings instead of text, outcomes encoded as floating-point values, nested public keys encoded as arrays instead of maps, content-type headers encoded as integers, protected headers encoded as null, and signatures of zero length.
- Previous role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Role-as-bstr, timestamp-as-text, and null-payload self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2RoleAsBstrTimestampAsTextAndNullPayloadSelfCheckTest` documenting that closed schemas must reject roles encoded as byte strings instead of text, timestamps encoded as text strings, nested public-key coordinates encoded as text, COSE_Sign1 payloads or signatures encoded as null, and key identifiers of incorrect length.
- Previous key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, and earlier review support remain. No other changes.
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
