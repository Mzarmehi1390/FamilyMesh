# FamilyMesh Project Status

Last updated: 2026-12-04

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch, high-S complements (0001–0004), missing outcome, missing exact-decision, missing public-key, missing role, missing applicant key ID, exact-binding note, oversize request-id (257 bytes), nested extra label, non-lexicographic map order, exact-owner-decision oversize, empty request-id, empty nonce, empty family-id, version out of range, invalid role, empty applicant key ID, public-key-as-bstr, created-at-as-float, key-id-as-tstr, outcome-as-integer, empty outcome, version-as-tstr, family-id cross-binding, exact 32-byte nonce/key-id length, role-as-integer, outcome-as-bstr, overlong version, and extra top-level label; not production parser/verifier. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. KVM enabled; storage-instrumentation green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Android CI runs #645 and #646 on head `2d0b5f0` completed successfully (verify + storage-instrumentation).
- Prior empty-nonce fixture failure (run #640) was fixed. Unit-test reports continue to be uploaded on every verify run.
- Prior run [#588](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47187662868) on head `dd766997ea1b067df364f36f40495638ed6f876a` was fully green after KVM enablement.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches).
2. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
3. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
4. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-04 updates

- Added length, type, and remaining high-S fixtures (exact 32-byte nonce/key-id, role-as-integer, outcome-as-bstr, overlong version, extra top-level label, high-S for KAT 0003/0004).
- Added cross-binding and additional type-mismatch fixtures (key-id-as-tstr, outcome-as-integer, empty outcome, version-as-tstr, family-id match).
- Confirmed Android CI green on head `2d0b5f0` (runs #645/#646).
- Added public-key-as-bstr and created-at-as-float type-mismatch fixtures.
- Diagnosed and fixed the empty-nonce self-check hex fixture using the unit-test-reports artifact from run #640.
- Added empty request-id, empty family-id, empty nonce, version-out-of-range, invalid-role, and empty applicant-key-id fixtures.
- Room remains v7. No production claims.
