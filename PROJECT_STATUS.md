# FamilyMesh Project Status

Last updated: 2026-12-04

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch, high-S complements for all four primitive KATs, missing outcome; not production parser/verifier. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. KVM enabled; storage-instrumentation green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Prior Android CI on `develop/agent-ready` head `16b21b1b5a3cfef64eaf2be1d97e5e3db9dc636e` completed successfully for both `verify` and `storage-instrumentation`.
- High-S complements now documented for KATs 0001–0004. Missing-outcome length assertion previously fixed.
- Unit-test reports continue to be uploaded on every verify run.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases, high-S policy fixtures).
2. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
3. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
4. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-04 updates

- Added high-S self-checks for KAT 0003 (applicant-acceptance) and KAT 0004 (initial-owner-trust).
- Diagnosed and fixed the missing-outcome self-check length assertion using the unit-test-reports artifact.
- High-S and missing-outcome review fixtures cover all four primitive KATs; they remain review-only.
- Room remains v7. No production claims.
