## 2026-12-08 — Nested-y-as-indefinite-integer, unprotected-as-indefinite-text, content-type-as-indefinite-array, version-as-indefinite-map, signature-as-indefinite-array, and family-id-as-indefinite-bstr self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedYAsIndefiniteIntegerUnprotectedAsIndefiniteTextAndContentTypeAsIndefiniteArraySelfCheckTest` documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length integers, unprotected headers encoded as indefinite-length text, content types encoded as indefinite-length arrays, versions encoded as indefinite-length maps, signatures encoded as indefinite-length arrays, and family identifiers encoded as indefinite-length byte strings.
- Fixed a prior self-check mutation in `CoseV2NestedCrvAsIndefiniteTextUnprotectedAsIndefiniteMapAndContentTypeAsIndefiniteBstrSelfCheckTest` so the nested-crv-as-indefinite-text fixture actually produces a different encoding.
- Previous nested-x-as-indefinite-integer / unprotected-as-indefinite-array / content-type-as-indefinite-map, nested-kty-as-indefinite-text / unprotected-as-indefinite-integer / algorithm-as-indefinite-array, and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
