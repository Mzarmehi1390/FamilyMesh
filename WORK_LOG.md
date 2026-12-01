# FamilyMesh Work Log

## 2026-12-01 — CI: update GitHub Actions to Node.js 24-compatible versions

### Observation / Action

- Recent Android CI runs on develop/agent-ready emitted Node.js 20 deprecation annotations for `actions/checkout@v4`, `actions/setup-java@v4`, `gradle/actions/setup-gradle@v4`, and `actions/upload-artifact@v4`.
- Updated the workflow to `checkout@v5`, `setup-java@v5`, and `setup-gradle@v5` (upload-artifact remains v4 which is still widely compatible).
- No test logic, Room schema, or runtime change.

### Impact

- Clears deprecation warnings and aligns with current GitHub Actions Node.js 24 runtime requirements.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Confirm the new CI run on the feature branch is green.
- Continue protocol-review support and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-12-01 — Fix COSE payload sketch self-check compilation

### Observation / Action

- Android CI on develop/agent-ready failed the verify job because `CoseV2PayloadSketchSelfCheckTest` did not compile: unresolved references to `shr` and `and` on `Byte` in the minimal CBOR decoder.
- Updated the decoder to extract the major type and additional info via unsigned Int arithmetic (`next().toInt() and 0xFF`).
- No runtime, schema, or idempotency change.

### Impact

- Unit tests that protect the published complete-payload sketch fixtures now compile and can run on CI. Latest Android CI on develop/agent-ready is green.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (cross-binding cases or independent second-implementation verification against the self-checked targets) and additional storage coverage as designs allow.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
