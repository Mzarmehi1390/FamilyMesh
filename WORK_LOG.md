## 2026-12-08 — Nested-kty-as-indefinite-integer, unprotected-as-indefinite-array, algorithm-as-indefinite-map, signature-as-indefinite-array, outcome-as-indefinite-text, and family-id-as-indefinite-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedKtyAsIndefiniteIntegerUnprotectedAsIndefiniteArrayAndAlgorithmAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested key types encoded as indefinite-length integers, unprotected headers encoded as indefinite-length arrays, algorithms encoded as indefinite-length maps, signatures encoded as indefinite-length arrays, outcomes encoded as indefinite-length text, and family identifiers encoded as indefinite-length arrays.
- Previous nested-crv-as-indefinite-integer (hex fixed), nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-08 — Fix nested-crv-as-indefinite-integer self-check hex replacement

### Observation / Action

- Corrected the hex substring in `CoseV2NestedCrvAsIndefiniteIntegerUnprotectedAsIntegerAndAlgorithmAsBstrSelfCheckTest.nestedCrvAsIndefiniteIntegerIsDifferentEncoding` from the non-matching `"2001"` to the actual CBOR encoding `"0201"` (label 2 = definite integer 1 / P-256). The replacement now produces a different encoding (`"021f"`), so the self-check asserts as intended.
- Previous nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile now correctly demonstrate the rejected encoding. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
