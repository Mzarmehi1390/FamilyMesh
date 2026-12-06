## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

- Added pure-Kotlin fixtures in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` for missing y-coordinates, key-type as text, short signatures, algorithm as positive integer, and payload as integer.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Wrong-curve, large-timestamp, and mutated-content-type self-checks

- Added pure-Kotlin fixtures in `CoseV2WrongCurveLargeTimestampAndMutatedContentTypeSelfCheckTest` for wrong curve identifiers, 64-bit oversized timestamps, missing x-coordinates, mutated content-type media types, and non-empty unprotected headers.
- Previous content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Content-type as bstr and empty payload self-checks

- Added pure-Kotlin fixtures in `CoseV2ContentTypeAsBstrAndEmptyPayloadSelfCheckTest` for content-type encoded as bstr (instead of tstr) and empty COSE_Sign1 payloads.
- Previous empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Empty content-type and wrong COSE tag self-checks

- Added pure-Kotlin fixtures in `CoseV2EmptyContentTypeAndWrongTagSelfCheckTest` for empty content-type and non-18 tags on COSE_Sign1.
- Previous negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Negative timestamp and empty protected header self-checks

- Added pure-Kotlin fixtures in `CoseV2NegativeTimestampAndEmptyProtectedSelfCheckTest` for negative timestamps and empty protected headers on COSE_Sign1.
- Previous request-id type / zero-component, indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Request-id type and zero-component signature self-checks

- Added pure-Kotlin fixtures in `CoseV2RequestIdTypeAndZeroComponentSelfCheckTest` for request-id as bstr (vs tstr), family-id/role as integer, and zero R/S signature components.
- Previous indefinite-nonce hex-pattern fix, high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — CI fix: indefinite-nonce hex pattern in self-check

- Corrected definiteNonce/indefiniteNonce constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` so the indefinite-length substitution produces a distinct encoding and the unit-test assertion passes.
- Previous high-S/trailing-byte fixtures, hex-pattern fixes, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — High-S complement and trailing-byte self-checks

- Added pure-Kotlin fixtures in `CoseV2HighSComplementAndTrailingByteSelfCheckTest` for high-S signature complements and trailing bytes on COSE_Sign1 objects.
- Previous CI fix for hex-pattern mismatches, overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — CI fix: self-check hex pattern mismatches

- Corrected preferred HEX constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` and `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` so that documented substitutions actually differ from preferred encodings. Prior patterns did not match, causing unit-test failures.
- Previous overlong-integer/content-type, indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, and earlier fixtures remain. Continue protocol-review support.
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
