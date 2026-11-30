# FamilyMesh Work Log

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

## 2026-11-29 — COSE negative-test outline restored and expanded with KAT 0002 mutations

### Observation / Action

- Restored the full `docs/architecture/decisions/vectors/cose-v2-negative-test-outline.md` (previously reduced to a placeholder) and expanded it with concrete paste-ready mutations from KAT 0002 (payload bit-flip, trailing bytes, zero-R, kid mismatch) plus short payload-schema negative sketches based on the review proposal.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed behavior is more complete across artifact contexts and maps more clearly to the payload schema proposal.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (remaining KAT concrete examples for 0003/0004 or complete-payload sketches) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
