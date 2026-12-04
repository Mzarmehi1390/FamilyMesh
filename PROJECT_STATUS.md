# FamilyMesh Project Status

Last updated: 2026-12-04

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch, high-S complements, missing outcome, missing exact-decision, missing public-key, missing role, missing applicant key ID, exact-binding note, oversize request-id (257 bytes), nested extra label, non-lexicographic map order, exact-owner-decision oversize, empty request-id, empty nonce, version out of range, invalid role, empty applicant key ID, protocol-version as tstr, artifact-type as tstr, empty family-id, empty outcome, and exact-decision as tstr; not production parser/verifier. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. KVM enabled; storage-instrumentation green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Android CI on previous heads (including run #626 on `17a3b0af`) completed successfully: both `verify` and `storage-instrumentation` green.
- Type-mismatch and empty-family-id self-checks added; next verify job expected green. Unit-test reports continue to be uploaded on every verify run.
- Prior run [#588](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47187662868) on head `dd766997ea1b067df364f36f40495638ed6f876a` was fully green after KVM enablement.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Confirm the next Android CI verify job remains green after the type-mismatch and empty-family-id self-checks.
2. Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures).
3. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
4. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
5. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-04 updates

- Added protocol-version-as-tstr, artifact-type-as-tstr, empty family-id, empty outcome, and exact-decision-as-tstr fixtures.
- Added empty request-id, empty nonce, version-out-of-range, invalid-role, and empty applicant-key-id fixtures.
- Added oversize request-id, nested extra-label, non-lexicographic map-order, and exact-owner-decision oversize fixtures.
- Added missing-role and missing-applicant-key-id fixtures plus exact-binding documentation.
- Added missing-required-label fixtures for applicant-acceptance and initial-owner-trust sketches.
- Diagnosed and fixed the missing-outcome self-check length assertion using the unit-test-reports artifact.
- High-S and missing-outcome review fixtures added and corrected; they remain review-only.
- Room remains v7. No production claims.
