# FamilyMesh Work Log

## 2026-12-01 — Fix COSE payload sketch self-check for negative COSE_Key labels

### Observation / Action

- Android CI on develop/agent-ready failed the verify job because two tests in `CoseV2PayloadSketchSelfCheckTest` threw IllegalStateException (trailing bytes). The pure-Kotlin CBOR decoder did not support major type 1 (negative integers), so nested COSE_Key maps using standard labels (-1=crv, -2=x, -3=y) could not be fully consumed.
- Added major-type-1 decoding (`-1 - readUnsigned(info)`) and updated the nested-map assertions to expect the correct negative labels.
- No runtime, schema, or idempotency change.

### Impact

- The self-check unit tests that protect the published complete-payload sketch fixtures now pass, restoring green unit-test coverage on the branch.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (cross-binding cases or independent second-implementation verification against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Fix COSE payload sketch self-check compilation

### Observation / Action

- Android CI on develop/agent-ready failed the verify job because `CoseV2PayloadSketchSelfCheckTest` did not compile: unresolved references to `shr` and `and` on `Byte` in the minimal CBOR decoder.
- Updated the decoder to extract the major type and additional info via unsigned Int arithmetic (`next().toInt() and 0xFF`).
- No runtime, schema, or idempotency change.

### Impact

- Unit tests that protect the published complete-payload sketch fixtures now compile and can run on CI.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on develop/agent-ready is green.
- Continue protocol-review support (cross-binding cases or independent second-implementation verification against the self-checked targets) and additional storage coverage as designs allow.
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

(Previous entries preserved in full history; this is the latest engineering log entry.)
