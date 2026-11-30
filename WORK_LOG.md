# FamilyMesh Work Log

## 2026-11-30 — Complete-payload Sig_structure sketches and expanded negative mutations

### Observation / Action

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sigstructure-sketches.md` recording the deterministic protected-header, external-AAD, and Sig_structure assembly (non-signature portion) for each of the four complete payload sketches, reusing the exact constants from the matching primitive KATs.
- Expanded `cose-v2-negative-test-outline.md` with concrete paste-ready mutations derived from the complete-payload sketches (nonce bit-flip, missing/extra labels, outcome change, time-constraint violation, wrong nested curve).
- Updated the complete-payload vector guidance to link the new sketches.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have exact non-signature byte targets for the complete payloads.
- Fail-closed rejection checklist is more concrete for the full semantic fields.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (full signed complete-payload vectors from these sketches or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Complete-payload CBOR sketches

### Observation / Action

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sketches.md` with self-contained deterministic CBOR encodings for the four proposed artifact payloads (enrollment-proof, initial-owner-trust, owner-decision, applicant-acceptance) under the review-only schema labels.
- Updated `cose-v2-complete-payload-vector-guidance.md` to link the sketches as concrete starting material for independent second-implementation vectors.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for the independent-vector gate now includes ready payload encodings.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (produce full signed complete-payload vectors from the sketches or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Complete-payload COSE v2 vector guidance

### Observation / Action

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-vector-guidance.md` describing required inputs, acceptance criteria, and non-goals for a second independent implementation to produce complete (non-primitive) payload vectors once the payload schemas are frozen.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for the independent-vector gate is more concrete.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (produce or further specify complete-payload vectors) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Restore and expand COSE v2 negative-test outline

### Observation / Action

- Discovered that `docs/architecture/decisions/vectors/cose-v2-negative-test-outline.md` had been reduced to the single line `$(cat /tmp/negative-outline-updated.md)` by a previous automation error.
- Restored and re-expanded the outline with concrete paste-ready mutations for all four primitive KATs (payload bit-flip, trailing bytes, zero-R, kid mismatch), non-preferred encodings, zero scalars, indefinite lengths, cross-KAT AAD pairs, duplicate-key sketches, non-deterministic map reordering, and schema-derived rejection cases from the payload schema proposal.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed behavior is again complete and usable across all four primitive KATs plus schema-derived cases.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (independent second-implementation vectors or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Payload schema size analysis and schema-derived rejection sketches

### Observation / Action

- Expanded `docs/architecture/decisions/vectors/cose-v2-payload-schema-proposal.md` with per-artifact maximum payload size estimates under the proposed constraints.
- Appended concrete schema-derived rejection sketches (missing required labels, over-limit tstr, type mismatches, extra labels, time constraints, wrong crv, empty/oversize nested decision) to `cose-v2-negative-test-outline.md`.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed behavior is more complete and better mapped to the payload schema proposal.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (independent second-implementation vectors or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — COSE negative-test outline expanded with concrete KAT 0003 and 0004 mutations

### Observation / Action

- Expanded `docs/architecture/decisions/vectors/cose-v2-negative-test-outline.md` with concrete paste-ready mutations from KAT 0003 (applicant-acceptance) and KAT 0004 (initial-owner-trust): payload bit-flip, trailing bytes, zero-R, and kid mismatch.
- Concrete mutation coverage is now present for all four artifact contexts.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed behavior is complete across all four primitive KATs.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (complete-payload sketches or additional cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
