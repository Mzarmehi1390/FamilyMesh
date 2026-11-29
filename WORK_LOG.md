# FamilyMesh Work Log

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

## 2026-11-29 — Applicant/owner database isolation instrumentation

### Observation / Action

- ADR 0009/0014 called for verifying that applicant and owner repositories backed by separate database instances remain isolated.
- Added instrumentation test for two independent in-memory Room databases: applicant-side persistDecision records the decision and consumes its pending row; owner-side database retains its independent pending request and has no decision.
- No runtime, schema, or idempotency change.

### Impact

- Cross-installation isolation for applicant decision import is now explicitly instrumented.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new instrumentation test passes in CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — Concurrent nonce consumption instrumentation

### Observation / Action

- Added concurrent instrumentation tests for consumeNonce on the same nonce digest and on distinct nonces.
- Current behavior for the same nonce is exactly one success and one failure; both distinct nonces succeed and persist independent pending requests. No runtime, schema, or idempotency change.

### Impact

- Additional concurrent race cases for nonce consumption are now instrumented and their present fail-closed outcomes are explicit.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new instrumentation tests pass in CI.
- Continue protocol-review support and additional storage concurrency coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
