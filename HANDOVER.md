## 2026-11-30 — Complete-payload Sig_structure sketches and expanded negative mutations

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sigstructure-sketches.md` with protected-header, external-AAD, and Sig_structure assembly sketches (non-signature portion) for the four complete payload encodings.
- Expanded `cose-v2-negative-test-outline.md` with concrete paste-ready mutations derived from the complete-payload sketches (payload bit-flip, missing/extra labels, outcome change, time constraint, wrong curve).
- Updated the complete-payload vector guidance to link the new Sig_structure sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Complete-payload CBOR sketches

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sketches.md` with self-contained deterministic CBOR encodings for the four proposed artifact payloads under the review-only schema.
- Updated the complete-payload vector guidance to point at the sketches as starting material for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Complete-payload COSE v2 vector guidance

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-vector-guidance.md` describing required inputs, acceptance criteria, and non-goals for a second independent implementation to produce complete (non-primitive) payload vectors once schemas are frozen.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Restore and expand COSE v2 negative-test outline

- Restored `cose-v2-negative-test-outline.md` after it had been reduced to a shell command by a previous automation error.
- Re-expanded the outline with concrete paste-ready mutations for all four primitive KATs (payload bit-flip, trailing bytes, zero-R, kid mismatch), non-preferred encodings, zero scalars, indefinite lengths, cross-KAT AAD pairs, duplicate-key sketches, non-deterministic map reordering, and schema-derived rejection cases.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Payload schema size analysis and schema-derived rejection sketches

- Expanded `cose-v2-payload-schema-proposal.md` with per-artifact maximum payload size estimates under the proposed constraints.
- Appended concrete schema-derived rejection sketches (missing labels, over-limit tstr, type mismatches, extra labels, time constraints, wrong crv, empty/oversize nested decision) to `cose-v2-negative-test-outline.md`.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — COSE negative-test outline expanded with concrete KAT 0003 and 0004 mutations

- Added paste-ready payload bit-flip, trailing-bytes, zero-R, and kid-mismatch examples derived from the applicant-acceptance (KAT 0003) and initial-owner-trust (KAT 0004) primitive fixtures.
- Concrete mutation coverage is now complete across all four artifact contexts (0001–0004).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-30
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Continue protocol-review support (independent second-implementation vectors for complete payloads using the new Sig_structure sketches, or further cross-binding cases) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates. Confirm any new CI runs remain green.
