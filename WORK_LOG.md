# FamilyMesh Work Log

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

## 2026-12-02 — Fix COSE negative self-check mutations to reach intended rejection paths

### Observation / Action

- The previous structural rejection mutations for array major type and map-in-array did not produce complete CBOR, so the pure-Kotlin decoder failed earlier (IllegalArgumentException or ClassCastException) instead of reaching the explicit non-map / non-array checks. Updated the cases to use minimal complete structures (`8101` and `d2a10101`) so they throw the expected exceptions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with correctly-failing self-check fixtures that independent second implementations can rely on.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Fix COSE sketch negative self-check decoder and expand structural rejections

### Observation / Action

- The previous expansion of negative self-checks introduced a failing unit test (`enrollmentProofSketchRejectsArrayMajorType`) because `decodeMap` performed an unchecked cast that threw `ClassCastException` instead of the expected `IllegalStateException`. Fixed the decoder to explicitly reject non-map values with `error(...)` and added two further structural cases (map major type in the COSE_Sign1 array position, and a non-18 tag).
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
