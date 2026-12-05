## 2026-12-05 — Signature-as-array and protected-as-map self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2SignatureAsArrayAndProtectedAsMapSelfCheckTest` documenting that closed schemas must reject signatures encoded as arrays (instead of bstr), protected headers encoded as maps (instead of bstr), COSE_Sign1 arrays missing the signature element, and nested public keys with wrong kty.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Outcome-mutation and nested-type self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2OutcomeMutationAndNestedTypeSelfCheckTest` documenting that closed schemas must reject owner-decision outcome mutations (APPROVED vs REJECTED), nested public keys encoded as bstr instead of maps, non-integer timestamps, and exact-owner-decision values that are not valid COSE_Sign1 objects.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, WORK_LOG, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries from earlier commits preserved in repository history.)
