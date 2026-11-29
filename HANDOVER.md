## 2026-11-29 — Wrong-version rejection unit tests for all four v1 transfer codecs

- Added unit tests that mutated version integers in FMER1, FMOD1, FMJA1, and FMOT1 envelopes are rejected by the respective text codecs before further parsing.
- Documents present fail-closed behavior. No runtime, schema, or protocol change.
- Latest Android CI on develop/agent-ready remains green. This branch will be checked by CI.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-29
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Continue protocol-review support and storage instrumentation gaps (further concurrency cases once designs are approved) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates. Confirm CI green on this branch after the new unit tests.
