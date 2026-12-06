## 2026-12-06 — Overlong-integer and content-type mismatch self-checks

- Added pure-Kotlin fixtures in `CoseV2OverlongIntegerAndContentTypeSelfCheckTest` for overlong CBOR integer encodings, payload-as-text, content-type context mismatch, and untagged COSE_Sign1.
- Previous indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Indefinite-string and simple-value self-checks

- Added pure-Kotlin fixtures in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` for indefinite-length text/byte strings and simple-value type mismatches.
- Previous signature-length/timestamp-order, nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Signature length and timestamp order self-checks

- Added pure-Kotlin fixtures in `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` for non-64-byte signatures and non-positive or unordered timestamps.
- Previous nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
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
