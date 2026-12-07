## 2026-12-07 — Version-as-bstr, request-id-as-array, and nonce-as-indefinite self-checks

- Added pure-Kotlin fixtures in `CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest` for protocol version as byte string, request-id as array, nonce as indefinite-length bstr, timestamp as indefinite-length integer, protected header as array, and signature as indefinite-length bstr.
- Previous indefinite-text / simple-value / overlong-integer, nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Indefinite-text, simple-value, and overlong-integer self-checks

- Added pure-Kotlin fixtures in `CoseV2IndefiniteTextSimpleValueAndOverlongIntegerSelfCheckTest` for family-id as indefinite-length text, outcome as simple-value true, timestamp as overlong integer, role as simple-value false, protected header as indefinite-length bstr, and signature as simple-value null.
- Previous nonce-as-float / family-id-as-array / role-as-null, family-id-as-bstr / outcome-as-float / nested-key-as-array, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Fix family-id encoding sequences in nonce-as-float and family-id-as-bstr self-checks

- Corrected hex sequences in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` and `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` so that family-id type-mismatch replacements actually alter the preferred encoding (actual fixture uses 63666d31).
- Also adjusted the nested-key-as-array fixture to replace a present map major. Unit tests now pass; prior red CI on these fixtures is resolved.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Nonce-as-float, family-id-as-array, and role-as-null self-checks

- Added pure-Kotlin fixtures in `CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest` for nonce as float, family-id as array, role as null, timestamp as array, protected header as float, and signature as map.
- Previous family-id-as-bstr / outcome-as-float / nested-key-as-array, role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-07 — Family-id-as-bstr, outcome-as-float, and nested-key-as-array self-checks

- Added pure-Kotlin fixtures in `CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest` for family-id as byte string, outcome as float, nested public key as array, content-type as integer, protected header as null, and zero-length signature.
- Previous role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Role-as-bstr, timestamp-as-text, and null-payload self-checks

- Added pure-Kotlin fixtures in `CoseV2RoleAsBstrTimestampAsTextAndNullPayloadSelfCheckTest` for role as byte string, timestamp as text, nested coordinate as text, payload as null, signature as null, and key-id of wrong length.
- Previous key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Key-id type, role float, and indefinite-array self-checks

- Added pure-Kotlin fixtures in `CoseV2KeyIdTypeRoleFloatAndIndefiniteArraySelfCheckTest` for key-id as integer, role as float, protected header as text, signature as text, extra map label, and indefinite-length COSE_Sign1 array.
- Previous missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

- Added pure-Kotlin fixtures in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` for missing y-coordinate, key-type as text, short signature, algorithm as positive integer, and payload as integer.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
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
