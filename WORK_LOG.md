## 2026-12-08 — Nested-x-as-indefinite-integer, unprotected-as-indefinite-array, content-type-as-indefinite-map, version-as-indefinite-bstr, signature-as-indefinite-text, and family-id-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteIntegerUnprotectedAsIndefiniteArrayAndContentTypeAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length integers, unprotected headers encoded as indefinite-length arrays, content types encoded as indefinite-length maps, versions encoded as indefinite-length byte strings, signatures encoded as indefinite-length text, and family identifiers encoded as indefinite-length maps.
- Previous nested-kty-as-indefinite-text / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, nested-crv-as-indefinite-text / unprotected-as-indefinite-map / content-type-as-indefinite-bstr, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-08 — Nested-kty-as-indefinite-text, unprotected-as-indefinite-integer, algorithm-as-indefinite-array, signature-as-indefinite-map, outcome-as-indefinite-integer, and request-id-as-indefinite-text self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsIndefiniteTextUnprotectedAsIndefiniteIntegerAndAlgorithmAsIndefiniteArraySelfCheckTest` documenting that closed schemas must reject nested key types encoded as indefinite-length text, unprotected headers encoded as indefinite-length integers, algorithms encoded as indefinite-length arrays, signatures encoded as indefinite-length maps, outcomes encoded as indefinite-length integers, and request identifiers encoded as indefinite-length text.
- Previous nested-crv-as-indefinite-text / unprotected-as-indefinite-map / content-type-as-indefinite-bstr, nested-y-as-indefinite-map / unprotected-as-indefinite-bstr / algorithm-as-indefinite-bstr, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-08 — Nested-crv-as-indefinite-text, unprotected-as-indefinite-map, content-type-as-indefinite-bstr, version-as-indefinite-array, signature-as-indefinite-integer, and family-id-as-indefinite-text self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteTextUnprotectedAsIndefiniteMapAndContentTypeAsIndefiniteBstrSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length text, unprotected headers encoded as indefinite-length maps, content types encoded as indefinite-length byte strings, versions encoded as indefinite-length arrays, signatures encoded as indefinite-length integers, and family identifiers encoded as indefinite-length text.
- Previous nested-y-as-indefinite-map / unprotected-as-indefinite-bstr / algorithm-as-indefinite-bstr, nested-x-as-indefinite-map / unprotected-as-indefinite-text / algorithm-as-indefinite-text, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-08 — Nested-y-as-indefinite-map, unprotected-as-indefinite-bstr, algorithm-as-indefinite-bstr, signature-as-indefinite-text, outcome-as-indefinite-bstr, and request-id-as-indefinite-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteMapUnprotectedAsIndefiniteBstrAndAlgorithmAsIndefiniteBstrSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length maps, unprotected headers encoded as indefinite-length byte strings, algorithms encoded as indefinite-length byte strings, signatures encoded as indefinite-length text, outcomes encoded as indefinite-length byte strings, and request identifiers encoded as indefinite-length arrays.
- Previous nested-x-as-indefinite-map / unprotected-as-indefinite-text / algorithm-as-indefinite-text, nested-crv-as-indefinite-map / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-08 — Nested-x-as-indefinite-map, unprotected-as-indefinite-text, algorithm-as-indefinite-text, signature-as-indefinite-map, outcome-as-indefinite-array, and request-id-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedXAsIndefiniteMapUnprotectedAsIndefiniteTextAndAlgorithmAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length maps, unprotected headers encoded as indefinite-length text, algorithms encoded as indefinite-length text, signatures encoded as indefinite-length maps, outcomes encoded as indefinite-length arrays, and request identifiers encoded as indefinite-length maps.
- Previous nested-crv-as-indefinite-map / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, nested-kty-as-indefinite-integer / unprotected-as-indefinite-array / algorithm-as-indefinite-map, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
