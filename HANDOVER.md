## 2026-11-29 — P-256 parser exact re-encoding hardening (CI unit-test fix)

- `P256PublicKeyParser` now requires byte-identical JCA re-encoding of an accepted SPKI before returning the key. This rejects trailing bytes and other non-exact representations that `X509EncodedKeySpec` previously accepted.
- Fixes the failing `rejectsExtraTrailingBytesAfterValidSpki` unit test that was red on Android CI. Local `:core:identity:testDebugUnitTest` is green after the change.
- No schema, protocol, idempotency, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged. Authorization remains fail-closed.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-29
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the new Android CI run on develop/agent-ready is fully green (verify + storage-instrumentation). Continue protocol-review support (additional KAT negative cases or schema sketches) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
