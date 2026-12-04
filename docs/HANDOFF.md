## 2026-12-04 — Unit-test red fixed (high-S outcome removeSuffix)

- Diagnosed `CoseV2HighSAndSchemaNegativeSelfCheckTest.ownerDecisionMissingOutcomeIsSmallerEncoding`: `removeSuffix` was a no-op because version bytes follow the outcome field.
- Fix on `fix/highs-selfcheck-outcome-suffix-20261204` with explicit field strip and secp256r1 n−s checks. Expect green `verify` after merge.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Unit-test reports now uploaded on every verify run

- Added always() artifact upload for unit-test reports and results so the current red verify job (and future failures) expose exact failing tests.
- High-S pure-Kotlin self-checks still pass in isolation. Diagnosis of the full suite failure continues.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh — AI / automation handoff

**Repository:** https://github.com/Mzarmehi1390/FamilyMesh  
**Default branch:** `main`  
**Preferred agent branch:** `develop/agent-ready`

This file is the short entry point. Detailed history lives in the longer docs.

| Doc | Use |
| --- | --- |
| [HANDOVER.md](../HANDOVER.md) | Authoritative next actions, blockers, CI notes |
| [PROJECT_STATUS.md](../PROJECT_STATUS.md) | Capability matrix and verification evidence |
| [WORK_LOG.md](../WORK_LOG.md) | Chronological engineering log |
| [docs/roadmap.md](./roadmap.md) | Milestone checklist |
| [docs/AGENTS.md](./AGENTS.md) | Rules for coding agents |

## Next exact engineering action

Merge the high-S self-check fix and confirm green `verify` on `develop/agent-ready`. Continue protocol-review support (additional KATs, cross-binding, schema rejections, high-S policy fixtures) and remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Hard invariants (never violate)

- Native Android only (Kotlin, Compose, existing modules). No central messaging backend.
- NEVER claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
