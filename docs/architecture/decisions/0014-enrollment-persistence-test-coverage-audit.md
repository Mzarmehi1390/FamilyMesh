

## 2026-11-29 — Concurrent nonce consumption instrumentation

`EnrollmentNonceDaoInstrumentedTest` now includes:

- `consumeNonce_concurrentSameNonce_oneSucceedsOneFails`: two concurrent calls with the same nonce digest produce exactly one `true` and one `false`; exactly one pending request is stored.
- `consumeNonce_concurrentDistinctNonces_bothSucceed`: two concurrent calls with distinct nonce digests both return `true` and persist independent pending requests.

This documents present Room behavior. No runtime, schema, or idempotency change was made. Room remains v7; ADR 0006/0008/0012 gates unchanged.
