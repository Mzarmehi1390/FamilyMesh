# FamilyMesh Work Log

## 2026-11-30 — CBOR sketch self-check and P-256 parser negative expansion

### Observation / Action

- Added `CoseV2PayloadSketchSelfCheckTest` that hard-codes the four review-only complete-payload CBOR sketches and verifies their preferred-deterministic structure (map sizes, integer labels, tstr values, bstr lengths, nested COSE_Key maps) with a minimal test-only decoder. This makes the sketches self-verifying without introducing a production COSE parser.
- Expanded `P256PublicKeyParserTest` with additional negative cases: flipped internal byte, leading zero, and internal zero insertion. These complement the existing trailing-byte and curve rejection tests.
- No runtime, schema, protocol, or authorization change.

### Impact

- Protocol-review support now has an executable check that the published sketch hexes match the documented structure.
- Existing P-256 import boundary has broader negative coverage.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new unit tests pass in CI.
- Continue protocol-review support (full signed complete-payload vectors or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-30 — Complete-payload CBOR sketches

### Observation / Action

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sketches.md` with self-contained deterministic CBOR encodings for the four proposed artifact payloads (enrollment-proof, initial-owner-trust, owner-decision, applicant-acceptance) under the review-only schema labels.
- Updated `cose-v2-complete-payload-vector-guidance.md` to link the sketches as concrete starting material for independent second-implementation vectors.
- No runtime, schema, or idempotency change.

### Impact

- Protocol-review checklist for the independent-vector gate now includes ready payload encodings.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (produce full signed complete-payload vectors from the sketches or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
