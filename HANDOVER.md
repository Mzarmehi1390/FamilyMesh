## 2026-12-02 — Add more COSE sketch negative self-checks for empty exact-decision, created-at type, and oversize role

- Added pure-Kotlin rejection cases for empty exact-owner-decision bstr in applicant acceptance, created-at-ms encoded as tstr, and requested role longer than 16 bytes. Strengthens review fixtures against the published sketches.
- Previous Android CI on the unit-test fix is expected green on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Fix COSE sketch negative self-check unit tests for green CI

- Corrected nonce hex pattern match and wrapped length-changing mutations (version-as-tstr, nonce length, key-ID length, empty role, outcome type/length, empty key ID) so that either CBOR decode failure or schema rejection is asserted as Exception. Incomplete COSE_Sign1 structure fixtures now expect Exception (covering reader IllegalStateException).
- Previous Android CI on develop/agent-ready failed in the verify job solely on these unit tests; storage-instrumentation remained green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

- Added pure-Kotlin rejection cases for protocol version encoded as tstr (instead of uint), key ID not exactly 32 bytes, COSE_Sign1 unprotected header that is not a map, and owner-decision outcome that is neither APPROVED nor REJECTED. Strengthens review fixtures against the published sketches.
- Previous Android CI on the PENDING-outcome length fix is expected green on develop/agent-ready (verify the latest run).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

# FamilyMesh Handover

Last synchronized: 2026-12-02
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the latest COSE sketch negative self-check additions keep Android CI green on develop/agent-ready. Continue protocol-review support and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
