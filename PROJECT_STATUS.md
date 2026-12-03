# FamilyMesh Project Status

Last updated: 2026-12-03

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch; not production parser/verifier. CI verify green. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. Currently green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Latest Android CI on `develop/agent-ready` head `708863167e28d665ac20245ef48ea3f6c1b39a7c`: both `verify` and `storage-instrumentation` green (runs #566 push / #567 PR).
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases).
2. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
3. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
4. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-03 updates

- Added pure-Kotlin negative self-checks for Zero-R/S, missing nonce, and kid mismatch.
- Fixed hex pattern in `applicantAcceptanceRejectsEmptyKeyId`; Android CI fully green.
- Restored full CoseV2SketchNegativeSelfCheckTest.
- Added official Gradle 8.13 Wrapper. CI workflow restored, actions bumped to v5, switched to ./gradlew, triggers on develop/agent-ready.
- Historical schema export workflow also bumped to Actions v5 for Node 24 compatibility.
- Room remains v7. No production claims.
