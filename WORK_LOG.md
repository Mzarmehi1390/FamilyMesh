# FamilyMesh Work Log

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

## 2026-11-30 — Complete-payload Sig_structure sketches and expanded negative mutations

### Observation / Action

- Added `docs/architecture/decisions/vectors/cose-v2-complete-payload-sigstructure-sketches.md` recording the deterministic protected-header, external-AAD, and Sig_structure assembly (non-signature portion) for each of the four complete payload sketches, reusing the exact constants from the matching primitive KATs.
- Expanded `cose-v2-negative-test-outline.md` with concrete paste-ready mutations derived from the complete-payload sketches (nonce bit-flip, missing/extra labels, outcome change, time-constraint violation, wrong nested curve).
- Updated the complete-payload vector guidance to link the new sketches.
- No runtime, schema, or idempotency change.

### Impact

- Independent second-implementation vectors now have exact non-signature byte targets for the complete payloads.
- Fail-closed rejection checklist is more concrete for the full semantic fields.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the documentation-only commits do not affect CI.
- Continue protocol-review support (full signed complete-payload vectors from these sketches or further cross-binding cases) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
