## 2026-12-09 — Additional COSE v2 type-mismatch self-checks (key-id-as-false, nonce-as-false, request-id-as-false, nested-kty-as-false, nested-crv-as-false, family-id-as-false)

### Observation / Action

- Added two pure-Kotlin self-check classes documenting that closed schemas must reject key identifiers encoded as the false simple value, nonces encoded as the false simple value, request identifiers encoded as the false simple value, nested key types encoded as the false simple value, nested curves encoded as the false simple value, and family identifiers encoded as the false simple value.
- Previous fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures strengthened with additional schema-rejection cases. Unit tests expected to pass. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-09 — Additional COSE v2 type-mismatch self-checks (nested-x-as-false, nested-y-as-false, algorithm-as-false, content-type-as-false, outcome-as-false, version-as-false)

### Observation / Action

- Added two pure-Kotlin self-check classes documenting that closed schemas must reject nested x-coordinates encoded as the false simple value, nested y-coordinates encoded as the false simple value, algorithms encoded as the false simple value, content types encoded as the false simple value, outcomes encoded as the false simple value, and versions encoded as the false simple value.
- Previous fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures strengthened with additional schema-rejection cases. Unit tests expected to pass. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-09 — Additional COSE v2 type-mismatch self-checks (nested-y-as-true, nested-crv-as-true, nested-kty-as-true, content-type-as-true, algorithm-as-true, signature-as-true)

### Observation / Action

- Added two pure-Kotlin self-check classes documenting that closed schemas must reject nested y-coordinates encoded as the true simple value, nested curves encoded as the true simple value, nested key types encoded as the true simple value, content types encoded as the true simple value, algorithms encoded as the true simple value, and signatures encoded as the true simple value.
- Previous fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures strengthened with additional schema-rejection cases. Unit tests expected to pass. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-09 — Additional COSE v2 type-mismatch self-checks (nested-y-as-indefinite-null, unprotected-as-indefinite-null, content-type-as-indefinite-null, algorithm-as-indefinite-null, signature-as-indefinite-null, outcome-as-indefinite-null, nested-kty-as-null, nested-crv-as-null, nested-x-as-true)

### Observation / Action

- Added three pure-Kotlin self-check classes documenting that closed schemas must reject nested y-coordinates encoded as indefinite-length null, unprotected headers encoded as indefinite-length null, content types encoded as indefinite-length null, algorithms encoded as indefinite-length null, signatures encoded as indefinite-length null, outcomes encoded as indefinite-length null, nested key types encoded as null, nested curves encoded as null, and nested x-coordinates encoded as the true simple value.
- Previous fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures strengthened with additional schema-rejection cases. Unit tests expected to pass. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-09 — Additional COSE v2 type-mismatch self-checks (nested-x-as-indefinite-array, unprotected-as-false, outcome-as-null, algorithm-as-null, signature-as-false, version-as-indefinite-null)

### Observation / Action

- Added two pure-Kotlin self-check classes documenting that closed schemas must reject nested x-coordinates encoded as indefinite-length arrays, unprotected headers encoded as the false simple value, outcomes encoded as null, algorithms encoded as null, signatures encoded as false, and versions encoded as indefinite-length null.
- Previous hex-pattern fixes and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures strengthened with additional schema-rejection cases. Unit tests expected to pass. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
