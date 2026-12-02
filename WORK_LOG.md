# FamilyMesh Work Log

## 2026-12-02 — Expand COSE sketch negative self-checks for field lengths, binary types, indefinite encodings, and major-type rejections

### Observation / Action

- Added pure-Kotlin rejection cases to the review-only fixtures for wrong-length or non-bstr nonces, wrong-length or non-bstr COSE_Key coordinates, indefinite-length text strings, float major type where integers are expected, duplicate map keys (documenting the production closed-schema requirement), and non-map/non-bstr elements inside tagged COSE_Sign1. Strengthens the self-check decoder and structure assertions.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger, correctly-failing self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run is green.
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
