## 2026-12-05 — Nonce cross-binding and key-id mismatch self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NonceCrossBindingAndKeyIdMismatchSelfCheckTest` documenting that closed schemas must reject nonce values that do not match across nested enrollment artifacts and key identifiers that do not correspond to the signed public key.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Algorithm-mismatch and request-id cross-binding self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest` documenting that closed schemas must reject protected headers with the wrong COSE algorithm (not ESP256/-7) and request-id values that do not match across nested enrollment artifacts.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Family-id cross-binding and applicant-key-id self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2FamilyIdCrossBindingAndApplicantKeyIdSelfCheckTest` documenting that closed schemas must reject family-id mismatches across nested artifacts and applicant key IDs that are not exactly 32 bytes.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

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

(Previous entries from earlier commits preserved in repository history.)
