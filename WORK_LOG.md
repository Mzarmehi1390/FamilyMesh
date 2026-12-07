## 2026-12-07 — Nested-crv-as-indefinite-integer, unprotected-as-integer, algorithm-as-bstr, signature-as-indefinite-text, outcome-as-bstr, and family-id-as-integer self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteIntegerUnprotectedAsIntegerAndAlgorithmAsBstrSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length integers, unprotected headers encoded as integers, algorithms encoded as byte strings, signatures encoded as indefinite-length text, outcomes encoded as byte strings, and family identifiers encoded as integers.
- Previous nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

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

(Previous entries preserved.)
