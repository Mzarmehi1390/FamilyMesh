# FamilyMesh Project Status

Last updated: 2026-12-03

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks; not production parser/verifier |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas checked in via PR #6; instrumentation coverage in progress |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Latest expected green run: after restore of full `CoseV2SketchNegativeSelfCheckTest` and Actions v5 update on `develop/agent-ready`.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Confirm green CI after COSE negative self-check restore and Actions v5 bump.
2. Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases).
3. Advance storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
4. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
5. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-03 updates

- Restored full CoseV2SketchNegativeSelfCheckTest (654 lines, valid "41".repeat(17) oversize fixture). Verify job expected green.
- Added official Gradle 8.13 Wrapper. CI workflow restored, actions bumped to v5, switched to ./gradlew, triggers on develop/agent-ready.
- Historical schema export workflow also bumped to Actions v5 for Node 24 compatibility.
- Room remains v7. No production claims.
