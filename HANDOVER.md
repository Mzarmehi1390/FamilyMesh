## 2026-12-04 — Type-mismatch and empty-family-id self-checks

- Added pure-Kotlin self-checks documenting that protocol-version and artifact-type encoded as tstr, empty family-id, empty outcome, and exact-owner-decision as tstr produce encodings a closed schema must reject.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Empty-field and range self-checks

- Added pure-Kotlin self-checks documenting that empty request-id, empty nonce, version outside the expected range (only 2 is valid), unrecognized role strings, and empty applicant key IDs produce encodings a closed schema must reject.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

