## 2026-12-05 — Algorithm, signature, and encoding self-checks added

- Added pure-Kotlin fixtures in `CoseV2AlgorithmSignatureAndEncodingSelfCheckTest` for wrong COSE algorithms, empty signatures, negative protocol versions, nonces as integers, overlong created-at encodings, and empty nested key maps.
- Previous duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Duplicate-label and missing-time self-checks added

- Added pure-Kotlin fixtures in `CoseV2DuplicateLabelAndMissingTimeSelfCheckTest` for duplicate map labels, missing created-at-ms, and non-positive timestamps.
- Previous nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Nested-key curve/kty and range self-checks added

- Added pure-Kotlin fixtures in `CoseV2NestedKeyAndRangeSelfCheckTest` for nested COSE_Key wrong kty/crv, empty role, protocol version zero/high, and missing nested kty.
- Previous empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Empty-field and nested-structure self-checks added

- Added pure-Kotlin fixtures in `CoseV2EmptyFieldAndNestedStructureSelfCheckTest` for empty request-id/family-id, indefinite nested COSE_Key maps, missing nested y-coordinate, request-id cross-binding, and empty exact-owner-decision.
- Previous artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, empty-field, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Artifact-type, coordinate, and encoding self-checks added

- Added pure-Kotlin fixtures in `CoseV2ArtifactTypeAndCoordinateSelfCheckTest` for mismatched artifact-type, nested COSE_Key x-coordinate wrong length, y-coordinate as tstr, empty outcome, invalid role string, and overlong nonce length encoding.
- Previous length/type/high-S, cross-binding, type-mismatch, empty-field, and oversize fixtures remain. Continue protocol-review support.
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

Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches) and remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Hard invariants (never violate)

- Native Android only (Kotlin, Compose, existing modules). No central messaging backend.
- NEVER claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
