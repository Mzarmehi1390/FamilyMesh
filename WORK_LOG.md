# FamilyMesh Work Log

## 2026-11-29 — Concurrent finalization and nonce instrumentation

### Observation / Action

- ADR 0014 and HANDOVER called for further concurrency cases beyond the same-artifact receipt-time race.
- Added three instrumentation tests in EnrollmentNonceDaoInstrumentedTest:
  - concurrent exact same-device finalization (idempotent: one FINALIZED, one ALREADY_FINALIZED);
  - concurrent conflicting finalization signatures (one FINALIZED, one CONFLICT);
  - concurrent same-nonce consumption (one success, one failure).
- Current Room behavior is documented. No runtime, schema, or idempotency change.

### Impact

- Additional concurrent DAO paths are now instrumented and their present fail-closed or idempotent outcomes are explicit.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new instrumentation tests pass in CI.
- Continue protocol-review support and additional storage concurrency coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-28 — Concurrent same-artifact receipt-time instrumentation

### Observation / Action

- ADR 0014 identified a race where concurrent imports of the same signed FMOD1 with different local recordedAtEpochMillis could return one success and one conflict because full entity equality includes the observer-only receipt time.
- Added sequential and concurrent instrumentation tests in EnrollmentNonceDaoInstrumentedTest that exercise this case.
- Current behavior is one RECORDED and one CONFLICT; the stored row is one of the candidates and the pending request is consumed. No runtime, schema, or idempotency change.

### Impact

- The previously undocumented concurrent receipt-time race is now instrumented and its present fail-closed outcome is explicit. Idempotency decision remains open.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new instrumentation tests pass in CI.
- Continue protocol-review support and additional storage concurrency coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
