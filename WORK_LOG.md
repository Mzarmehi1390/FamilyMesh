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

(Previous entries preserved.)
