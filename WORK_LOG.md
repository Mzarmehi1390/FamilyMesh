# FamilyMesh Work Log

## 2026-11-29 — COSE zero-S, duplicate-key, and non-deterministic map concrete examples

### Observation / Action

- Expanded the COSE v2 negative-test outline with a paste-ready zero-S signature mutation, a duplicate protected-header key sketch, and a non-deterministic map reordering example derived from KAT 0001.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed scalar range, duplicate-key rejection, and deterministic-CBOR ordering is more concrete.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — COSE zero-scalar and indefinite-payload concrete examples

### Observation / Action

- Expanded the COSE v2 negative-test outline with a paste-ready zero-R signature mutation and an indefinite-length payload example derived from KAT 0001.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for fail-closed scalar range and deterministic-CBOR rules is more concrete.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commit does not affect CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — P-256 parser negative expansion and COSE cross-KAT AAD notes

### Observation / Action

- Expanded P256PublicKeyParserTest with additional truncated SPKI lengths, trailing-byte rejection after a valid encoding, and longer random buffers.
- Expanded the COSE v2 negative-test outline with explicit cross-context external-AAD substitution pairs covering all four KATs.
- No runtime, schema, or idempotency change.

### Impact

- Fail-closed public-key parsing and protocol-review checklists are more thoroughly documented.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit tests pass in CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — Canonical Base64URL round-trip expansion and concurrent identical decision instrumentation

### Observation / Action

- CanonicalBase64Url already rejected non-canonical forms. Expanded unit tests with exhaustive 1–16 byte round-trips and residual-length rejections for 5–7 characters.
- Added instrumentation test for concurrent identical persistDecision calls on the same decision entity and timestamp. Current behavior is one RECORDED and one ALREADY_RECORDED; the stored row matches and the pending request is consumed.
- No runtime, schema, or idempotency change.

### Impact

- Fail-closed Base64URL decoding and concurrent exact decision import are more thoroughly documented by tests.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit and instrumentation tests pass in CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
