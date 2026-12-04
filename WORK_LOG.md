## 2026-12-04 — Type-mismatch and empty-family-id self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2TypeMismatchSelfCheckTest` documenting that protocol-version or artifact-type encoded as tstr, empty family-id, empty outcome, and exact-owner-decision as tstr produce encodings a closed schema must reject.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and the negative-test outline.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Confirm green verify job. Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

