# FamilyMesh Work Log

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

## 2026-12-01 — Correct COSE payload sketches to preferred shortest integer encodings

### Observation / Action

- After adding overlong-encoding rejection, the positive self-check tests failed because the published sketch hex strings used overlong 4-byte encodings (`1a0000000N`) for the small timestamp integers.
- Corrected the hex constants in `CoseV2PayloadSketchSelfCheckTest` and `CoseV2SketchNegativeSelfCheckTest`, and updated `cose-v2-complete-payload-sketches.md` to use the shortest preferred form (single byte). Dependent complete tagged COSE_Sign1 objects that embed the prior encodings remain for reference; their signatures cover the previous payloads.
- No runtime, schema, or idempotency change.

### Impact

- The self-check unit tests that protect the published complete-payload sketch fixtures now pass under the strict preferred-CBOR decoder, restoring expected green unit-test coverage on the branch.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Enforce preferred CBOR integer encoding in COSE sketch self-checks

### Observation / Action

- The negative self-check for overlong integer encodings was failing because the pure-Kotlin CBOR reader accepted non-shortest forms. Added RFC 8949 preferred-encoding checks so that additional-info 24/25/26 are rejected when the value fits in a shorter encoding.
- Applied the same check to both `CoseV2SketchNegativeSelfCheckTest` and `CoseV2PayloadSketchSelfCheckTest` for consistency.
- No runtime, schema, or idempotency change.

### Impact

- Unit tests that protect the published complete-payload sketch fixtures now reject overlong encodings as intended, restoring expected green unit-test coverage on the branch.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Negative self-checks for COSE sketches and tagged objects

### Observation / Action

- Added pure-Kotlin unit tests (`CoseV2SketchNegativeSelfCheckTest`) that reject trailing bytes, overlong integer encodings, and simple mutations on the published review-only complete-payload sketches and tagged COSE_Sign1 objects.
- Strengthens the self-check fixtures so independent second implementations can rely on documented rejection behavior for the published targets.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with additional negative coverage on the self-checked fixtures.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (further cross-binding or schema-rejection cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Fix COSE payload sketch self-check for negative COSE_Key labels

### Observation / Action

- Android CI on develop/agent-ready failed the verify job because two tests in `CoseV2PayloadSketchSelfCheckTest` threw IllegalStateException (trailing bytes). The pure-Kotlin CBOR decoder did not support major type 1 (negative integers), so nested COSE_Key maps using standard labels (-1=crv, -2=x, -3=y) could not be fully consumed.
- Added major-type-1 decoding (`-1 - readUnsigned(info)`) and updated the nested-map assertions to expect the correct negative labels.
- No runtime, schema, or idempotency change.

### Impact

- The self-check unit tests that protect the published complete-payload sketch fixtures now pass, restoring green unit-test coverage on the branch.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (cross-binding cases or independent second-implementation verification against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
