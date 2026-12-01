# FamilyMesh Work Log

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

## 2026-12-01 — Expand COSE sketch negative self-checks for schema rejections

### Observation / Action

- Expanded the pure-Kotlin decoder and tests in `CoseV2SketchNegativeSelfCheckTest` to reject extra labels (by closed map-size check), type mismatches (role as uint), time-constraint violations (expires-at equal to created-at), and wrong curve in nested COSE_Key on the published complete-payload sketches.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger self-check fixtures that independent second implementations can rely on for documented rejection behavior against schema proposals.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Expand COSE sketch negative self-checks for indefinite length and unsupported major types

### Observation / Action

- The existing negative self-checks covered trailing bytes, simple overlong integers, and basic mutations. Expanded the pure-Kotlin decoder and tests in `CoseV2SketchNegativeSelfCheckTest` to also reject indefinite-length maps (additional info 31), array major type in place of map, additional overlong mutations on other small integers, and indefinite-length arrays inside tagged COSE_Sign1 objects.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with stronger self-check fixtures that independent second implementations can rely on for documented rejection behavior.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
