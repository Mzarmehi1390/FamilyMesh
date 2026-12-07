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

## 2026-12-07 — Timestamp-as-float, role-as-array, outcome-as-text, nested-key-as-text, nonce-as-text, and algorithm-as-text self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2TimestampAsFloatRoleAsArrayAndNestedKeyAsTextSelfCheckTest` documenting that closed schemas must reject timestamps encoded as floating-point values, roles encoded as arrays, outcomes encoded as text strings, nested public keys encoded as text strings, nonces encoded as text strings, and algorithms encoded as text strings.
- Previous family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, version-as-float / request-id-as-integer / role-as-indefinite-text, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Family-id-as-indefinite-text, outcome-as-negative, nested-y-as-text, extra-label, signature-as-float, and algorithm-as-float self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2FamilyIdAsIndefiniteTextOutcomeAsNegativeAndNestedYAsTextSelfCheckTest` documenting that closed schemas must reject family identifiers encoded as indefinite-length text, outcomes encoded as negative integers, nested public-key y-coordinates encoded as text strings, extra top-level labels in the payload map, signatures encoded as floating-point values, and algorithms encoded as floating-point values.
- Previous version-as-float / request-id-as-integer / role-as-indefinite-text, version-as-bstr / request-id-as-array / nonce-as-indefinite, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
