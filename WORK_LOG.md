# FamilyMesh Work Log

## 2026-12-01 — Additional schema-rejection and cross-binding negatives for COSE sketches

### Observation / Action

- Extended the pure-Kotlin negative self-check suite with cases that reject wrong artifact-type (cross-binding), extra unknown payload labels, and private-key material in nested COSE_Key maps.
- Strengthens the published review fixtures so independent second implementations can rely on documented rejection behavior for additional schema and binding deviations.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review support remains expanded with additional negative coverage on the self-checked fixtures.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the associated CI run is green.
- Continue protocol-review support and additional storage coverage as designs allow.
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

(Previous entries preserved in full history; this is the latest engineering log entry.)
