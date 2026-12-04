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

## 2026-12-04 — Cross-binding and additional type-mismatch self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2CrossBindingAndTypeSelfCheckTest` documenting that applicant key-id must be bstr (not tstr), outcome must be tstr (not integer), empty outcome must be rejected, version must be integer (not tstr), and that family-id must exactly match across enrollment-proof and owner-decision under the proposed binding rules.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — CI confirmed green on 2d0b5f0; type-mismatch self-checks

### Observation / Action

- Android CI runs #645 (push) and #646 (PR) on head `2d0b5f0` completed successfully. Both `verify` and `storage-instrumentation` jobs are green.
- Added pure-Kotlin self-checks in `CoseV2TypeMismatchNegativeSelfCheckTest` documenting that initial-owner-trust owner-public-key must be a map (not bstr) and that enrollment-proof created-at-ms must be an integer (not float).
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- CI is green. Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Fix empty-nonce self-check hex fixture (unit tests red)

### Observation / Action

- Downloaded unit-test-reports artifact from Android CI run #640 (head `6c694ef`) which exposed the exact failure: `CoseV2EmptyAndRangeNegativeSelfCheckTest.enrollmentProofEmptyNonceIsSmallerEncoding` asserted a smaller encoding but the replace target did not match the published 32-byte nonce (short by four zero nibbles).
- Corrected the hex search to the exact published sketch encoding so the empty-bstr mutation produces a strictly shorter encoding.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Unit-test failure diagnosed and fixed. Protocol-review fixtures remain review-only. Next Android CI verify job is expected to pass. Storage-instrumentation remains green.

### Next

- Confirm green verify job. Continue protocol-review support (additional KATs, cross-binding, schema rejections) and remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries from earlier commits preserved in repository history.)
