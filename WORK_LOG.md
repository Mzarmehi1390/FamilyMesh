## 2026-12-05 — Algorithm, signature, and encoding self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2AlgorithmSignatureAndEncodingSelfCheckTest` documenting that closed schemas must reject wrong COSE algorithms (non-ESP256), empty/missing signatures, negative protocol versions, nonces encoded as integers, overlong created-at encodings, and empty nested COSE_Key maps.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Duplicate-label and missing-time self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2DuplicateLabelAndMissingTimeSelfCheckTest` documenting that duplicate map labels produce non-canonical encodings a closed schema must reject, that enrollment-proof sketches missing the created-at-ms label produce smaller encodings, and that non-positive timestamps differ from preferred positive encodings.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Nested-key curve/kty and range self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NestedKeyAndRangeSelfCheckTest` documenting that nested COSE_Key must use kty=EC2 and crv=P-256, that empty roles produce smaller encodings a closed schema must reject, that protocol version must be in the allowed range, and that missing nested kty produces a smaller map.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Empty-field and nested-structure self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2EmptyFieldAndNestedStructureSelfCheckTest` documenting that empty request-id and family-id produce smaller encodings a closed schema must reject, that nested COSE_Key maps must use definite preferred encoding (not indefinite), that missing nested coordinates produce smaller encodings, and that request-id must match across enrollment-proof and owner-decision under the proposed binding rules.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Artifact-type, coordinate, and encoding self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2ArtifactTypeAndCoordinateSelfCheckTest` documenting that enrollment-proof artifact-type must match the expected context, that nested COSE_Key coordinates must be exactly 32-byte bstrs, that empty outcomes and roles outside the allowed set must be rejected, and that overlong length encodings differ from preferred CBOR.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Length, type, and remaining high-S self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2LengthTypeAndHighSSelfCheckTest` documenting that high-S complements for KAT 0003 and 0004 differ from published low-S values, that nonce and key-id must be exactly 32 bytes, that role must be tstr (not integer), that outcome must be tstr (not bstr), that protocol version must use preferred short encoding, and that extra top-level labels produce larger encodings a closed schema must reject.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries from earlier commits preserved in repository history.)
