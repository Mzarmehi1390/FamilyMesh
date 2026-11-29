## 2026-11-29 — P-256 trailing-bytes rejection hardening

- P256PublicKeyParser now rejects inputs whose re-encoded SPKI length differs from the original (explicit trailing-byte rejection independent of JCA provider leniency).
- Previous unit-test expansion for truncated/random cases remains; the trailing-bytes test now passes consistently.
- No schema or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged. Authorization remains fail-closed.
- Latest Android CI on develop/agent-ready failed on the unit-test job due to the provider-dependent trailing-bytes case; this fix addresses it.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-29
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Continue protocol-review support (additional KAT negative cases or schema sketches) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates. Confirm CI green after this fix.
