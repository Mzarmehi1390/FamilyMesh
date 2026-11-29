# FamilyMesh Work Log

## 2026-11-29 — Wrong-version rejection unit tests for all four v1 transfer codecs

### Observation / Action

- Existing v1 transfer codecs already reject unsupported versions. Unit tests did not explicitly cover a mutated version integer.
- Added unit tests in EnrollmentProofTextCodecTest, EnrollmentDecisionTest, EnrollmentAcceptanceTest, and InitialOwnerTrustBundleTest that flip the version int from 1 to 2 and assert rejection.
- Documents present fail-closed behavior. No runtime, schema, or protocol change.

### Impact

- Wrong-version rejection is now explicit for FMER1, FMOD1, FMJA1, and FMOT1.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit tests pass in CI.
- Continue protocol-review support and additional storage concurrency coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — Concurrent opposite-outcome and conflicting-finalization instrumentation

### Observation / Action

- ADR 0014 called for concurrent opposite-artifact conflict coverage in addition to same-artifact receipt-time races.
- Added concurrent instrumentation tests for opposite-outcome applicant decision imports (APPROVED vs REJECTED) and for conflicting finalization signatures on the same request.
- Current behavior is one success (RECORDED or FINALIZED) and one CONFLICT; the stored row is one of the candidates and the pending request is consumed. No runtime, schema, or idempotency change.

### Impact

- Additional concurrent race cases for applicant decision import and owner finalization are now instrumented and their present fail-closed outcomes are explicit.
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
