## 2026-11-30 — Exact SHA-256 digests for complete-payload Sig_structures

- Published exact SHA-256 digests of the four deterministic Sig_structure CBOR encodings in `cose-v2-complete-payload-sigstructure-digests.md`.
- Updated the complete-payload vector guidance to point at the digests as non-cryptographic targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Exact Sig_structure CBOR encodings for complete-payload sketches

- Published the deterministic four-element Sig_structure CBOR byte strings for each of the four complete payload encodings in `cose-v2-complete-payload-sigstructure-sketches.md`.
- Updated the complete-payload vector guidance to point at the exact encodings as non-signature targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Complete-payload Sig_structure sketches and expanded negative mutations

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sigstructure-sketches.md` with protected-header, external-AAD, and Sig_structure assembly sketches (non-signature portion) for the four complete payload encodings.
- Expanded `cose-v2-negative-test-outline.md` with concrete paste-ready mutations derived from the complete-payload sketches (payload bit-flip, missing/extra labels, outcome change, time constraint, wrong curve).
- Updated the complete-payload vector guidance to link the new Sig_structure sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-30
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Continue protocol-review support (independent second-implementation vectors that now have exact Sig_structure and digest targets, or further cross-binding / signed complete-payload work) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates. Confirm any new CI runs remain green.
