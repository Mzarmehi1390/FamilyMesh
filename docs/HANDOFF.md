## 2026-12-07 — Timestamp-as-float, role-as-array, outcome-as-text, nested-key-as-text, nonce-as-text, and algorithm-as-text self-checks

- Added pure-Kotlin fixtures in `CoseV2TimestampAsFloatRoleAsArrayAndNestedKeyAsTextSelfCheckTest` for timestamps as floating-point values, roles as arrays, outcomes as text strings, nested public keys as text strings, nonces as text strings, and algorithms as text strings.
- Previous family-id-as-indefinite-text / outcome-as-negative / nested-y-as-text, version-as-float / request-id-as-integer / role-as-indefinite-text, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Family-id-as-indefinite-text, outcome-as-negative, nested-y-as-text, extra-label, signature-as-float, and algorithm-as-float self-checks

- Added pure-Kotlin fixtures in `CoseV2FamilyIdAsIndefiniteTextOutcomeAsNegativeAndNestedYAsTextSelfCheckTest` for family-id as indefinite-length text, outcome as negative integer, nested y-coordinate as text, extra top-level payload label, signature as float, and algorithm as float.
- Previous version-as-float / request-id-as-integer / role-as-indefinite-text, version-as-bstr / request-id-as-array / nonce-as-indefinite, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Version-as-float, request-id-as-integer, and role-as-indefinite-text self-checks

- Added pure-Kotlin fixtures in `CoseV2VersionAsFloatRequestIdAsIntegerAndRoleAsIndefiniteTextSelfCheckTest` for protocol version as float, request-id as integer, role as indefinite-length text, nested x-coordinate as float, unprotected header as indefinite-length map, and signature component as negative integer.
- Previous version-as-bstr / request-id-as-array / nonce-as-indefinite, indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

- Added pure-Kotlin fixtures in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` for protocol version as byte string, request-id as array, nonce as indefinite-length bstr, timestamp as indefinite-length integer, protected header as array, and signature as indefinite-length bstr.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Continue protocol-review support.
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
