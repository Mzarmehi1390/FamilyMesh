## 2026-12-02 — Expand COSE sketch negative self-checks for field lengths, binary types, indefinite encodings, and major-type rejections

- Added pure-Kotlin rejection cases for wrong-length or non-bstr nonces, wrong-length or non-bstr COSE_Key coordinates, indefinite-length text, float major type, duplicate map keys (documenting that production closed-schema decoders must reject them), and non-map/non-bstr elements inside COSE_Sign1. Strengthens review fixtures against the published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on the feature branch will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-02 — Expand COSE sketch negative self-checks for type mismatches, invalid UTF-8, and COSE_Sign1 structure

- Added pure-Kotlin rejection cases for family ID encoded as bstr (instead of tstr), invalid UTF-8 in a required tstr field, COSE_Sign1 protected header that is not a bstr, five-element COSE_Sign1 array, and empty signature bstr. Strengthens review fixtures against the published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

- Added pure-Kotlin rejection cases for COSE_Sign1 array length other than 4, empty required tstr fields (family ID), expires-at before created-at, and wrong kty in nested COSE_Key. Strengthens review fixtures against the published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-02
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the expanded negative self-checks keep Android CI green. Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
