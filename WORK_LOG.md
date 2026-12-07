## 2026-12-07 — Nested-y-as-indefinite-bstr, unprotected-as-false, algorithm-as-indefinite-integer, signature-as-null, outcome-as-indefinite-integer, and family-id-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteBstrUnprotectedAsFalseAndAlgorithmAsIndefiniteIntegerSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length byte strings, unprotected headers encoded as the simple value false, algorithms encoded as indefinite-length integers, signatures encoded as null, outcomes encoded as indefinite-length integers, and family identifiers encoded as indefinite-length maps.
- Previous nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Nested-x-as-indefinite-bstr, unprotected-as-null, content-type-as-indefinite-text, signature-as-false, version-as-indefinite-text, and request-id-as-indefinite-bstr self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteBstrUnprotectedAsNullAndContentTypeAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length byte strings, unprotected headers encoded as null, content-types encoded as indefinite-length text, signatures encoded as the simple value false, protocol versions encoded as indefinite-length text, and request identifiers encoded as indefinite-length byte strings.
- Previous nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, request-id-as-indefinite-text / family-id-as-map / nested-y-as-null, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Nonce-as-map, role-as-indefinite-bstr, algorithm-as-null, key-id-as-indefinite-text, content-type-as-false, and version-as-indefinite-integer self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NonceAsMapRoleAsIndefiniteBstrAndAlgorithmAsNullSelfCheckTest` documenting that closed schemas must reject nonces encoded as maps, roles encoded as indefinite-length byte strings, algorithms encoded as null, key identifiers encoded as indefinite-length text, content-types encoded as the simple value false, and protocol versions encoded as indefinite-length integers.
- Previous request-id-as-indefinite-text / family-id-as-map / nested-y-as-null, request-id-as-float / family-id-as-indefinite-bstr / nested-x-as-null, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Request-id-as-indefinite-text, family-id-as-map, nested-y-as-null, protected-as-false, outcome-as-map, and timestamp-as-bstr self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2RequestIdAsIndefiniteTextFamilyIdAsMapAndNestedYAsNullSelfCheckTest` documenting that closed schemas must reject request identifiers encoded as indefinite-length text strings, family identifiers encoded as maps, nested y-coordinates encoded as null, protected headers encoded as the simple value false, outcomes encoded as maps, and timestamps encoded as byte strings.
- Previous request-id-as-float / family-id-as-indefinite-bstr / nested-x-as-null, nested-kty-as-float / unprotected-as-true / role-as-indefinite-map, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Request-id-as-float, family-id-as-indefinite-bstr, nested-x-as-null, protected-as-true, outcome-as-array, and timestamp-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2RequestIdAsFloatFamilyIdAsIndefiniteBstrAndNestedXAsNullSelfCheckTest` documenting that closed schemas must reject request identifiers encoded as floating-point values, family identifiers encoded as indefinite-length byte strings, nested x-coordinates encoded as null, protected headers encoded as the simple value true, outcomes encoded as arrays, and timestamps encoded as indefinite-length maps.
- Previous nested-kty-as-float / unprotected-as-true / role-as-indefinite-map, nonce-as-array / family-id-as-null / nested-crv-as-text, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Nested-kty-as-float, unprotected-as-true, role-as-indefinite-map, nonce-as-null, outcome-as-null, and algorithm-as-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsFloatUnprotectedAsTrueAndRoleAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested key types encoded as floating-point values, unprotected headers encoded as the simple value true, roles encoded as indefinite-length maps, nonces encoded as null, outcomes encoded as null, and algorithms encoded as arrays.
- Previous nonce-as-array / family-id-as-null / nested-crv-as-text, key-id-as-float / content-type-as-float / version-as-null, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
