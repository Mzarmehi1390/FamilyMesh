## 2026-12-08 — Nested-y-as-indefinite-array, unprotected-as-indefinite-integer, content-type-as-indefinite-map, version-as-indefinite-text, signature-as-indefinite-map, and request-id-as-indefinite-text self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteArrayUnprotectedAsIndefiniteIntegerAndContentTypeAsIndefiniteMapSelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length arrays, unprotected headers encoded as indefinite-length integers, content types encoded as indefinite-length maps, versions encoded as indefinite-length text, signatures encoded as indefinite-length maps, and request identifiers encoded as indefinite-length text.
- Previous nested-crv-as-indefinite-array / unprotected-as-indefinite-array / content-type-as-indefinite-integer, nested-crv-as-indefinite-bstr / algorithm-as-indefinite-map / outcome-as-indefinite-array, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
