## 2026-12-08 — Nested-crv-as-indefinite-bstr, algorithm-as-indefinite-map, outcome-as-indefinite-array, request-id-as-indefinite-integer, signature-as-indefinite-text, and family-id-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedCrvAsIndefiniteBstrAlgorithmAsIndefiniteMapAndOutcomeAsIndefiniteArraySelfCheckTest` documenting that closed schemas must reject nested curve identifiers encoded as indefinite-length byte strings, algorithms encoded as indefinite-length maps, outcomes encoded as indefinite-length arrays, request identifiers encoded as indefinite-length integers, signatures encoded as indefinite-length text, and family identifiers encoded as indefinite-length maps.
- Previous nested-kty-as-indefinite-map / unprotected-as-indefinite-false / content-type-as-indefinite-integer, nested-y-as-indefinite-integer / unprotected-as-indefinite-text / content-type-as-indefinite-array, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
