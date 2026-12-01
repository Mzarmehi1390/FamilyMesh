## 2026-12-01 — Additional negative self-checks for remaining COSE payload sketches

- Extended `CoseV2SketchNegativeSelfCheckTest` with trailing-byte and overlong-integer rejection cases for the initial-owner-trust and applicant-acceptance sketches, plus a simple key-material mutation check on the enrollment-proof sketch.
- Strengthens the pure-Kotlin review fixtures so independent second implementations can rely on documented rejection behavior for all four published sketches.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI will re-run on this branch.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Correct COSE payload sketches to preferred shortest integer encodings

- Updated the review-only complete-payload sketch hex strings (and matching test constants) so small timestamp integers use the shortest preferred CBOR form instead of the previous overlong 4-byte form. The strict preferred-encoding decoder now accepts the published sketches, restoring green unit tests.
- Dependent complete tagged COSE_Sign1 objects that embed the prior encodings remain for reference; their signatures cover the previous payloads.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Enforce preferred CBOR integer encoding in COSE sketch self-checks

- Added overlong-encoding rejection (RFC 8949 §4.2.1) to the pure-Kotlin CBOR readers in both `CoseV2SketchNegativeSelfCheckTest` and `CoseV2PayloadSketchSelfCheckTest`. Overlong integers (e.g. 0x19 for values <256) now throw IllegalStateException, making the enrollmentProofSketchRejectsOverlongInteger test pass as designed.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Negative self-checks for COSE sketches and tagged objects

- Added pure-Kotlin unit tests (`CoseV2SketchNegativeSelfCheckTest`) that reject trailing bytes, overlong integer encodings, and simple mutations on the published review-only complete-payload sketches and tagged COSE_Sign1 objects. Strengthens the self-check fixtures for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Fix COSE payload sketch self-check for negative COSE_Key labels

- Extended the pure-Kotlin CBOR decoder in `CoseV2PayloadSketchSelfCheckTest` to support major type 1 (negative integers). Nested COSE_Key maps now correctly decode standard labels (-1=crv, -2=x, -3=y). Assertions updated accordingly. This resolves the two unit-test failures that made the previous verify job red.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-01
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the additional negative self-check cases keep unit tests green. Continue protocol-review support (further cross-binding or schema-rejection cases against the self-checked targets) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
