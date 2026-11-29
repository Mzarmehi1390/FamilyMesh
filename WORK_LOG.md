# FamilyMesh Work Log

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

## 2026-11-29 — Canonical Base64URL negative-test expansion

### Observation / Action

- CanonicalBase64Url (used by all four enrollment transfer envelopes) already rejected padding, non-alphabet characters, and non-canonical re-encodings.
- Added unit tests for residual lengths of 1–3 characters and partial padding to make the non-canonical residual cases explicit.
- No runtime, schema, or idempotency change.

### Impact

- Fail-closed decoding of transfer envelopes is more thoroughly documented by tests.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit tests pass in CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
