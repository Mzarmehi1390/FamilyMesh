## 2026-12-07 — Nonce-as-array, family-id-as-null, nested-crv-as-text, content-type-as-null, timestamp-as-null, and signature-as-true self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NonceAsArrayFamilyIdAsNullAndNestedCrvAsTextSelfCheckTest` documenting that closed schemas must reject nonces encoded as arrays, family identifiers encoded as the simple value null, nested curve identifiers encoded as text strings, content types encoded as null, timestamps encoded as null, and signatures encoded as the simple value true.
- Previous key-id-as-float / content-type-as-float / version-as-null, timestamp-as-float / role-as-array / outcome-as-text, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Key-id-as-float, content-type-as-float, version-as-null, request-id-as-float, family-id-as-float, and signature-as-indefinite-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2KeyIdAsFloatContentTypeAsFloatAndVersionAsNullSelfCheckTest` documenting that closed schemas must reject key identifiers encoded as floating-point values, content types encoded as floating-point values, protocol versions encoded as the simple value null, request identifiers encoded as floating-point values, family identifiers encoded as floating-point values, and signatures encoded as indefinite-length maps.
- Previous timestamp-as-float / role-as-array / outcome-as-text, family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
