# FamilyMesh Project Status

Last updated: 2026-12-04

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch, high-S complements, missing outcome; not production parser/verifier. Unit tests currently red on latest heads. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. KVM enabled; storage-instrumentation green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Android CI verify job now uploads unit-test reports/results on every run (always()) to aid diagnosis of the current red unit-test suite.
- Runs after the high-S commit have a red `verify` job (unit tests exit 1). `storage-instrumentation` remains green.
- Prior run [#588](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47187662868) on head `dd766997ea1b067df364f36f40495638ed6f876a` was fully green after KVM enablement.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Inspect the new unit-test-reports artifact and fix the red unit-test job on `develop/agent-ready`.
2. Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases, high-S policy fixtures).
3. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
4. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
5. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-04 updates

- Added always-on unit-test report upload to Android CI verify job for diagnosis.
- Recorded current red `verify` job after high-S self-check commit while storage-instrumentation stays green.
- High-S and missing-outcome review fixtures added; they pass in isolation.
- Room remains v7. No production claims.
