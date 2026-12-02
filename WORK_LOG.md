# FamilyMesh Work Log
## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for protocol version encoded as tstr (instead of uint), key ID not exactly 32 bytes, COSE_Sign1 unprotected header that is not a map, and owner-decision outcome that is neither APPROVED nor REJECTED. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Fix CBOR length in ownerDecisionRejectsInvalidOutcome negative self-check

### Observation / Action

- Corrected the PENDING outcome mutation in the pure-Kotlin review fixture. The previous hex used length byte 0x68 for the 7-byte string "PENDING", producing invalid CBOR. decodeMap therefore threw before the assertThrows block, failing the unit test. Replaced with the correct 0x67 length so the test exercises the closed-schema rejection of an invalid outcome string.
- Previous Android CI on develop/agent-ready failed only in the verify job on this test; the storage-instrumentation job remained green.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Add more COSE sketch negative self-checks for version, nonce length, outcome, role, nested kty, and payload type

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for wrong protocol version, nonce not exactly 32 bytes, invalid owner-decision outcome string, empty role, wrong nested kty in applicant acceptance, and COSE_Sign1 payload not bstr. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Add applicant-acceptance negative self-checks for context, key ID, and curve

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for the applicant acceptance sketch: wrong context value (not 4), empty key ID (not exactly 32 bytes), and wrong curve in the nested COSE_Key. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Fix COSE sketch negative self-check for nonce-as-tstr mutation

- Corrected the enrollmentProofRejectsNonceAsTstr fixture mutation. The previous replace string did not match the actual hex (length mismatch), so the test received the original bstr and the assertion failed. Replaced the bstr major-type/length header (095820) with the tstr equivalent (097820) so the type mismatch is actually exercised and the self-check fails closed.
- Also restored the complete ENROLLMENT_PROOF_COSE constant that was accidentally truncated in an intermediate update.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.


## 2026-12-02 — Expand COSE sketch negative self-checks for duplicate keys, negative times, type mismatches, and COSE_Sign1 structure

### Observation / Action

- Strengthened the pure-Kotlin fixture decoder to reject duplicate map keys (fail closed on repeated labels). Added rejection cases for negative created-at-ms, nonce encoded as tstr instead of bstr, outcome encoded as uint instead of tstr, non-empty unprotected header in COSE_Sign1, and signature that is not a bstr. Also tightened decodeTaggedSign1 to require empty unprotected map, bstr payload, and bstr signature.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Harden COSE sketch negative self-check decoder for invalid UTF-8 and non-bstr protected headers

### Observation / Action

- Strengthened the pure-Kotlin fixture decoder to reject malformed UTF-8 in tstr values (using a strict CharsetDecoder) and to require that the first element of a tagged COSE_Sign1 array is a bstr (protected header). The previously added rejection cases now fail closed as intended.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Expand COSE sketch negative self-checks for type mismatches, invalid UTF-8, and COSE_Sign1 structure

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for family ID encoded as bstr instead of tstr, invalid UTF-8 in a required tstr field, COSE_Sign1 protected header that is not a bstr, five-element COSE_Sign1 array, and empty signature bstr. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for COSE_Sign1 array length other than exactly 4, empty required tstr fields (e.g. family ID), expires-at-ms before created-at-ms, and wrong kty in nested COSE_Key maps. Also strengthened the decodeTaggedSign1 helper to enforce the exact array length.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
