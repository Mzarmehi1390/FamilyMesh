## 2026-12-07 — Version-as-float, request-id-as-integer, and role-as-indefinite-text self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2VersionAsFloatRequestIdAsIntegerAndRoleAsIndefiniteTextSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as floating-point values, request identifiers encoded as integers, roles encoded as indefinite-length text strings, nested public-key x-coordinates encoded as floating-point values, unprotected headers encoded as indefinite-length maps, and signature components encoded as negative integers.
- Previous version-as-bstr / request-id-as-array / nonce-as-indefinite, indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` documenting that closed schemas must reject protocol versions encoded as byte strings, request identifiers encoded as arrays, nonces encoded as indefinite-length byte strings, timestamps using indefinite-length integer encodings, protected headers encoded as arrays, and signatures encoded as indefinite-length byte strings.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier review support remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
