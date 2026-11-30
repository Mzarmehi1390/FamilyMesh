# FamilyMesh Work Log

## 2026-11-30 — COSE v2 complete-payload Sig_structure digest self-check

### Observation / Action

- Added `CoseV2VectorDigestSelfCheckTest` in `:core:identity` unit tests. It hard-codes the four published complete-payload Sig_structure CBOR hex strings and asserts that their SHA-256 digests match the values recorded in `cose-v2-complete-payload-sigstructure-digests.md`.
- This provides a reproducible self-check that the review-draft vector fixtures are internally consistent. Independent second implementations can rely on the published targets.
- No parser, signer, runtime, schema, or authorization change.

### Impact

- Protocol-review support expanded with an executable consistency check for the complete-payload Sig_structure digests.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit test passes in CI.
- Continue protocol-review support (further cross-binding or independent second-implementation verification against the complete tagged COSE_Sign1 targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Harden emulator instrumentation retries against system crashes

### Observation / Action

- Android CI on develop/agent-ready failed storage-instrumentation because the emulator system crashed mid-suite (`INSTRUMENTATION_ABORTED: System has crashed`; expected 18 tests, received 17) even after the existing two-attempt retry.
- Updated `.github/workflows/android-ci.yml` to retry up to three times and explicitly recover the emulator (`adb emu kill`, `adb kill-server`, restart) between attempts. Timeout increased to 50 minutes.
- No test logic, Room schema, or runtime change.

### Impact

- Improves resilience of the API 31 instrumentation job against transient emulator crashes common on hosted runners.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready stays green.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Exact complete tagged COSE_Sign1 for complete-payload sketches

### Observation / Action

- Published exact complete tagged COSE_Sign1 (tag 18) byte strings for the four complete payload sketches in `cose-v2-complete-payload-cose-sign1.md`.
- Updated `cose-v2-complete-payload-vector-guidance.md` to reference the complete objects as full cryptographic targets for independent second implementations.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have concrete complete tagged COSE_Sign1 targets for the complete payloads.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (further cross-binding cases or independent second-implementation verification against these complete targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
