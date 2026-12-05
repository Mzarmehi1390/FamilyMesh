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

## 2026-12-05 — Unprotected-header and content-type self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2UnprotectedHeaderAndContentTypeSelfCheckTest` documenting that closed schemas must reject non-empty unprotected headers, missing or mismatched content-type values, and unprotected headers that are not maps.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Indefinite-length and signature-type self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2IndefiniteLengthAndSignatureTypeSelfCheckTest` documenting that closed schemas must reject indefinite-length maps, signatures encoded as integers, protected headers that are not byte strings, and COSE_Sign1 arrays with extra elements.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Long-signature, wrong-tag, and payload-type self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2LongSignatureWrongTagAndPayloadTypeSelfCheckTest` documenting that closed schemas must reject signatures longer than 64 bytes, COSE objects that do not use tag 18, payloads that are not maps, zero timestamps, and trailing bytes after a complete COSE_Sign1.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, WORK_LOG, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Algorithm/nonce self-check alignment and missing-alg/short-signature fixtures

### Observation / Action

- Aligned `CoseV2AlgorithmSignatureAndEncodingSelfCheckTest` replace targets with the actual checked-in sketch encodings so the pure-Kotlin fixtures correctly document rejection of non-ESP256 algorithms and non-bstr nonces.
- Added pure-Kotlin self-checks in `CoseV2MissingAlgAndShortSignatureSelfCheckTest` documenting that closed schemas must reject protected headers missing the alg label and signatures shorter than 64 bytes.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger and the previous unit-test failures are resolved. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries from earlier commits preserved in repository history.)
