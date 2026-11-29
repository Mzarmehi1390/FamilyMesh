## 2026-11-29 — Concurrent opposite-outcome and conflicting-finalization instrumentation

- Added concurrent instrumentation tests in EnrollmentNonceDaoInstrumentedTest for opposite-outcome applicant decision imports (APPROVED vs REJECTED) and for conflicting finalization signatures on the same request.
- Current Room behavior is one success (RECORDED or FINALIZED) and one CONFLICT; the stored row is one of the candidates and the pending request is consumed. No idempotency or runtime change was made.
- Documentation and test-only. Room remains v7. ADR 0006/0008/0012 gates unchanged. Authorization remains fail-closed.
- Latest Android CI on this branch remains green pending the new instrumentation run.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-29
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Continue protocol-review support and storage instrumentation gaps (further concurrency cases once designs are approved) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates. Confirm CI green on this branch after the new instrumentation tests.
