## 2026-12-02 — Add more COSE sketch negative self-checks for empty exact-decision, created-at type, and oversize role

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for empty exact-owner-decision bstr in applicant acceptance, created-at-ms encoded as tstr instead of uint, and requested role longer than 16 bytes. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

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

(Previous entries preserved in full history; this is the latest engineering log entry.)
