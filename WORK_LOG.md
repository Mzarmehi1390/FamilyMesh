# FamilyMesh Work Log

## 2026-11-30 — Harden emulator instrumentation against system crashes

### Observation / Action

- Latest Android CI on develop/agent-ready (run #46467143943) failed in storage-instrumentation with `INSTRUMENTATION_ABORTED: System has crashed` after 17/18 tests and an emulator-console start failure; the existing two-attempt retry was insufficient.
- Increased AVD memory to 3072 MiB, boot timeout to 1500 s, and retry count to 3 with explicit `adb kill-server` / `start-server` and longer settle times between attempts.
- Bumped checkout and setup-java to v5; cache key to v3.
- No runtime, schema, or idempotency change.

### Impact

- Reduces likelihood of flaky system crashes on the API 31 storage instrumentation job while preserving the single-command script constraint of android-emulator-runner.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI branch produces a green storage-instrumentation job.
- Continue protocol-review support against the published complete tagged COSE_Sign1 targets and additional storage coverage as designs allow.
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

## 2026-11-30 — Exact low-S R||S signatures for complete-payload digests

### Observation / Action

- Published exact low-S R||S (64-byte) signatures over the four Sig_structure digests in `cose-v2-complete-payload-signatures.md`.
- Updated `cose-v2-complete-payload-vector-guidance.md` to reference the signatures as cryptographic targets for independent second implementations.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have concrete signature targets for the complete payloads after ECDSA is applied under the low-S rule.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (full tagged COSE_Sign1 objects from these exact signature targets or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Exact SHA-256 digests for complete-payload Sig_structures

### Observation / Action

- Published exact SHA-256 digests of the four deterministic Sig_structure CBOR encodings in `cose-v2-complete-payload-sigstructure-digests.md`.
- Updated `cose-v2-complete-payload-vector-guidance.md` to reference the digests as non-cryptographic targets for independent second implementations.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have concrete digest targets for the complete payloads before ECDSA is applied.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (full signed complete-payload vectors from these exact digest targets or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Exact Sig_structure CBOR encodings for complete-payload sketches

### Observation / Action

- Published the exact deterministic CBOR encodings of the four-element Sig_structure arrays for each of the four complete payload sketches in `cose-v2-complete-payload-sigstructure-sketches.md`.
- Updated `cose-v2-complete-payload-vector-guidance.md` to reference the exact encodings as non-signature targets for independent second implementations.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have concrete byte-identical Sig_structure targets for the complete payloads before ECDSA is applied.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (full signed complete-payload vectors from these exact Sig_structure targets or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
