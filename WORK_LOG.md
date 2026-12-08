## 2026-12-08 — Nested-crv-as-indefinite-array, unprotected-as-indefinite-array, content-type-as-indefinite-integer, version-as-indefinite-bstr, signature-as-indefinite-integer, and family-id-as-indefinite-array self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteArrayUnprotectedAsIndefiniteArrayAndContentTypeAsIndefiniteIntegerSelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length arrays, unprotected headers encoded as indefinite-length arrays, content types encoded as indefinite-length integers, versions encoded as indefinite-length byte strings, signatures encoded as indefinite-length integers, and family identifiers encoded as indefinite-length arrays.
- Previous nested-crv-as-indefinite-bstr / algorithm-as-indefinite-map / outcome-as-indefinite-array, nested-kty-as-indefinite-map / unprotected-as-indefinite-false / content-type-as-indefinite-integer, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
