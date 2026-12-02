## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

- Added pure-Kotlin rejection cases for protocol version encoded as tstr (instead of uint), key ID not exactly 32 bytes, COSE_Sign1 unprotected header that is not a map, and owner-decision outcome that is neither APPROVED nor REJECTED. Strengthens review fixtures against the published sketches.
- Previous Android CI on the PENDING-outcome length fix is expected green on develop/agent-ready (verify the latest run).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Fix CBOR length in ownerDecisionRejectsInvalidOutcome negative self-check

- Corrected the PENDING outcome mutation hex. Previous length byte 0x68 was used for the 7-byte string "PENDING", producing invalid CBOR that caused decodeMap to throw outside assertThrows and fail the unit test. Replaced with correct 0x67 so the test exercises the closed-schema rejection.
- Previous Android CI on develop/agent-ready failed in the verify job solely due to this test. Instrumentation remained green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Add more COSE sketch negative self-checks for version, nonce length, outcome, role, nested kty, and payload type

- Added pure-Kotlin rejection cases for wrong protocol version, nonce not exactly 32 bytes, invalid owner-decision outcome string, empty role, wrong nested kty in applicant acceptance, and COSE_Sign1 payload not bstr. Strengthens review fixtures against the published sketches.
- Previous Android CI on the applicant-acceptance negative self-checks completed successfully on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Add applicant-acceptance negative self-checks for context, key ID, and curve

- Added pure-Kotlin rejection cases for applicant acceptance sketch: wrong context value, empty key ID (not 32 bytes), and wrong curve in nested COSE_Key. Strengthens review fixtures against the published sketches.
- Previous Android CI on the nonce-as-tstr mutation fix completed successfully on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Fix COSE sketch negative self-check for nonce-as-tstr mutation

- Corrected the enrollmentProofRejectsNonceAsTstr fixture mutation. The previous replace string did not match the actual hex (length mismatch), so the test received the original bstr and the assertion failed. Replaced the bstr major-type/length header (095820) with the tstr equivalent (097820) so the type mismatch is actually exercised and the self-check fails closed.
- Also restored the complete ENROLLMENT_PROOF_COSE constant that was accidentally truncated in an intermediate update.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Expand COSE sketch negative self-checks for duplicate keys, negative times, type mismatches, and COSE_Sign1 structure

- Strengthened the pure-Kotlin fixture decoder to reject duplicate map keys. Added rejection cases for negative created-at-ms, nonce as tstr, outcome as uint, non-empty unprotected header, and non-bstr signature. Strengthens review fixtures against the published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-02 — Harden COSE sketch negative self-check decoder for invalid UTF-8 and non-bstr protected headers

- Strengthened the pure-Kotlin fixture decoder to reject malformed UTF-8 sequences in tstr values and to require that the COSE_Sign1 protected header is a bstr. The previously added rejection cases now fail closed as intended.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change and is expected to return green.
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

Confirm the latest COSE sketch negative self-checks keep Android CI green on develop/agent-ready. Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
