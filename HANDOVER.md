## 2026-12-01 — Fix COSE sketch negative self-check decoder and expand structural rejections

- Fixed `decodeMap` in the pure-Kotlin review fixtures so non-map values (array major type) now throw `IllegalStateException` as expected by the negative tests. Added further rejection cases for map major type where the COSE_Sign1 array is required and for a non-18 tag.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green (previous failure was the mismatched exception type).
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Expand COSE sketch negative self-checks for schema rejections

- Added pure-Kotlin unit tests that reject extra labels (closed schema), role as uint, expires-at equal to created-at, and wrong curve in nested COSE_Key on the published review-only complete-payload sketches. Strengthens the self-check fixtures for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Expand COSE sketch negative self-checks for indefinite length and unsupported major types

- Added pure-Kotlin unit tests that reject indefinite-length maps, array major type in place of map, additional overlong integer mutations, and indefinite-length arrays inside tagged COSE_Sign1 objects. Strengthens the review-only self-check fixtures for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-01
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the decoder fix and expanded structural negative self-checks keep Android CI green on develop/agent-ready. Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
