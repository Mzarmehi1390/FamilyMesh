## 2026-12-05 — Nonce cross-binding and key-id mismatch self-checks

- Added pure-Kotlin fixtures in `CoseV2NonceCrossBindingAndKeyIdMismatchSelfCheckTest` for nonce mismatches and key-id binding failures across nested enrollment artifacts.
- Previous algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Algorithm-mismatch fixture encoding fix

- Corrected pure-Kotlin fixtures in `CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest` so wrong-alg and missing-alg cases use the actual published protected-header encoding `a30128` (ESP256 / -9).
- Previous algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Algorithm-mismatch and request-id cross-binding self-checks

- Added pure-Kotlin fixtures in `CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest` for wrong COSE algorithm in protected headers and request-id mismatches across nested artifacts.
- Previous family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Family-id cross-binding and applicant-key-id self-checks

- Added pure-Kotlin fixtures in `CoseV2FamilyIdCrossBindingAndApplicantKeyIdSelfCheckTest` for family-id mismatches and applicant key ID length constraints.
- Previous signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Signature-as-array and protected-as-map self-checks

- Added pure-Kotlin fixtures in `CoseV2SignatureAsArrayAndProtectedAsMapSelfCheckTest` for signatures as arrays, protected headers as maps, short COSE_Sign1 arrays, and wrong nested kty.
- Previous outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Continue protocol-review support.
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
