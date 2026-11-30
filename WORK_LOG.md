# FamilyMesh Work Log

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
