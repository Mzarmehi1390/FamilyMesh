## 2026-12-07 — Nested-crv-as-indefinite-integer, unprotected-as-integer, algorithm-as-bstr, signature-as-indefinite-text, outcome-as-bstr, and family-id-as-integer self-checks

- Added pure-Kotlin fixtures in `CoseV2NestedCrvAsIndefiniteIntegerUnprotectedAsIntegerAndAlgorithmAsBstrSelfCheckTest` for nested crv as indefinite integer, unprotected as integer, algorithm as bstr, signature as indefinite text, outcome as bstr, and family-id as integer.
- Previous nested-y-as-indefinite-bstr / unprotected-as-false / algorithm-as-indefinite-integer, nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nested-y-as-indefinite-bstr, unprotected-as-false, algorithm-as-indefinite-integer, signature-as-null, outcome-as-indefinite-integer, and family-id-as-indefinite-map self-checks

- Added pure-Kotlin fixtures in `CoseV2NestedYAsIndefiniteBstrUnprotectedAsFalseAndAlgorithmAsIndefiniteIntegerSelfCheckTest` for nested y as indefinite bstr, unprotected as false, algorithm as indefinite integer, signature as null, outcome as indefinite integer, and family-id as indefinite map.
- Previous nested-x-as-indefinite-bstr / unprotected-as-null / content-type-as-indefinite-text, nonce-as-map / role-as-indefinite-bstr / algorithm-as-null, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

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

Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches) and remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Hard invariants (never violate)

- Native Android only (Kotlin, Compose, existing modules). No central messaging backend.
- NEVER claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
