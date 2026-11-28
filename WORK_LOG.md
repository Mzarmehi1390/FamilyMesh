# FamilyMesh Work Log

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

## 2026-11-28 — Concrete trailing-bytes and indefinite-length mutation examples

### Observation / Action

- Negative-test outline described trailing bytes and indefinite length but lacked pasteable concrete sequences derived from a full KAT object.
- Added exact byte sequences (complete tagged COSE_Sign1 from KAT 0001 with trailing `00`, and an indefinite-length bstr prefix) to the outline.
- Documentation-only. No runtime codec, schema, cryptographic implementation, or authorization changes.

### Impact

- Reviewers have pasteable rejection cases for trailing data and indefinite-length encodings without any claim of parser implementation or profile approval.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (refine schema with feedback, complete positive vectors once labels discussed, additional corpus details).
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
