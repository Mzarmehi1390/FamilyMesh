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

## 2026-12-09 — Hex-pattern fixes for nested-crv-as-indefinite-array and nested-crv-as-indefinite-bstr self-checks

### Observation / Action

- Corrected the search strings in the two pure-Kotlin self-check classes so that `String.replace` actually mutates the review hex constants ("0201" exists; "0101" did not). This restores the intended demonstration that the mutated encoding differs.
- Previous nested-y-as-indefinite-array and earlier fixtures remain. No other changes.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Unit tests that were failing due to unmatched patterns are now expected to pass. Protocol-review fixtures remain review-only. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
