# FamilyMesh Work Log

## 2026-11-29 — Decision and finalization reopen durability instrumentation

### Observation / Action

- Added two file-backed database reopen tests to `EnrollmentNonceDaoInstrumentedTest`:
  - `databaseReopen_preservesDecisionAfterPersist`
  - `databaseReopen_preservesAuthenticatedDeviceAfterFinalization`
- Both verify that the stored artifact survives close/reopen, the pending request is consumed, exact re-import/re-finalization returns the already-recorded/finalized status, and conflicting variants return CONFLICT.
- ADR 0014 updated to record the coverage.

### Impact

- Storage instrumentation now covers durable persistence of both decision and finalization paths across process/database recreation.
- No schema, protocol, idempotency, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Next

- Confirm the new Android CI run on develop/agent-ready is fully green (verify + storage-instrumentation).
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-29 — P-256 parser exact re-encoding hardening (CI unit-test fix)

### Observation / Action

- `P256PublicKeyParser.decode` previously accepted SPKI encodings with trailing bytes because `X509EncodedKeySpec` / KeyFactory did not reject them. The unit test `rejectsExtraTrailingBytesAfterValidSpki` was therefore failing and Android CI `verify` was red.
- Added an exact byte-match check against `key.encoded` immediately after successful key generation. Non-identical re-encodings (trailing bytes, non-canonical DER) are now rejected.
- Local `:core:identity:testDebugUnitTest` is green after the change.

### Impact

- Fail-closed P-256-only public-key parsing is stronger at the import boundary.
- No schema, protocol, idempotency, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Next

- Confirm the new Android CI run on develop/agent-ready is fully green.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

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

(Previous entries preserved in full history; this is the latest engineering log entry.)
