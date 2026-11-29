# FamilyMesh Work Log

## 2026-11-29 — P-256 trailing-bytes rejection hardening

### Observation / Action

- Android CI unit tests failed on develop/agent-ready after the trailing-bytes test was added, because some JCA providers accept extra bytes after a valid SubjectPublicKeyInfo.
- Updated P256PublicKeyParser to reject inputs whose re-encoded form has a different length from the original input.
- No schema or authorization change.

### Impact

- Fail-closed public-key parsing is now consistent across platforms.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the unit tests pass in CI after this fix.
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

(Previous entries preserved in full history; this is the latest engineering log entry.)
