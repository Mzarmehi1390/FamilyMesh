# FamilyMesh Work Log

## 2026-11-29 — COSE negative-outline expansion with KAT 0002 and payload-schema sketches

### Observation / Action

- Expanded `docs/architecture/decisions/vectors/cose-v2-negative-test-outline.md` with concrete paste-ready mutations derived from KAT 0002 (payload bit-flip, trailing bytes, zero-R, kid mismatch) and short payload-schema negative sketches based on the review proposal.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed behavior is more complete across artifact contexts and maps more clearly to the payload schema proposal.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support (remaining KAT concrete examples or complete-payload sketches) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — Decision and finalization reopen durability instrumentation

### Observation / Action

- Added two file-backed database reopen tests to `EnrollmentNonceDaoInstrumentedTest`:
  - `databaseReopen_preservesDecisionAfterPersist`
  - `databaseReopen_preservesAuthenticatedDeviceAfterFinalization`
- Both verify that the stored artifact survives close/reopen, the pending request is consumed, exact re-import/re-finalization returns the already-recorded/finalized status, and conflicting variants return CONFLICT.
- ADR 0014 updated to record the coverage.

### Impact

- Storage instrumentation now covers durable persistence of both decision and finalization paths across process/database recreation.
- No schema, protocol, idempotency, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Next

- Confirm the new Android CI run on develop/agent-ready is fully green (verify + storage-instrumentation).
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
