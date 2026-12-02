## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

- Added pure-Kotlin rejection cases for COSE_Sign1 array length other than 4, empty required tstr fields (family ID), expires-at before created-at, and wrong kty in nested COSE_Key. Strengthens review fixtures against the published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-02 — Fix COSE negative self-check mutations to reach intended rejection paths

- Updated array-major-type and map-in-array cases to use minimal complete CBOR structures so the pure-Kotlin decoder reaches the explicit non-map / non-array checks and throws the expected exceptions instead of earlier parse failures.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Fix COSE sketch negative self-check decoder and expand structural rejections

- Fixed `decodeMap` in the pure-Kotlin review fixtures so non-map values (array major type) now throw `IllegalStateException` as expected by the negative tests. Added further rejection cases for map major type where the COSE_Sign1 array is required and for a non-18 tag.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green (previous failure was the mismatched exception type).
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-02
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the expanded negative self-checks keep Android CI green on develop/agent-ready. Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
