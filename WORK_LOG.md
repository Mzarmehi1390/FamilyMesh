# FamilyMesh Work Log

## 2026-12-01 — Fix CBOR sketch self-check compile error

### Observation / Action

- Android CI on develop/agent-ready failed the verify job because `CoseV2PayloadSketchSelfCheckTest` did not compile: unresolved references to `shr` and `and` on a `Byte`.
- Updated the minimal CBOR reader to promote each next byte to an unsigned `Int` (`toInt() and 0xff`) before extracting major type and additional info.
- No runtime, schema, or idempotency change.

### Impact

- The self-check unit tests for published complete-payload sketches now compile and can protect the documentation fixtures against drift.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the unit tests pass on CI.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Self-checks for COSE v2 complete-payload sketches, digests, and tagged objects

### Observation / Action

- Added pure-Kotlin unit tests that hard-code and self-verify the published review-only complete-payload CBOR sketches (`CoseV2PayloadSketchSelfCheckTest`), Sig_structure encodings and SHA-256 digests (`CoseV2VectorDigestSelfCheckTest`), and complete tagged COSE_Sign1 objects (`CoseV2CompleteCoseSign1SelfCheckTest`).
- Expanded `P256PublicKeyParserTest` with additional negative cases rejecting non-exact SPKI encodings (flipped internal byte, leading zero byte, inserted internal zero).
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have self-checked documentation fixtures that unit tests protect against accidental drift.
- P-256 import boundary has broader negative coverage for non-canonical encodings.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit tests pass on CI.
- Continue protocol-review support (cross-binding cases or independent second-implementation verification against the self-checked targets) and additional storage coverage as designs allow.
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
