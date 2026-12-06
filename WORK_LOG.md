## 2026-12-06 — CI fix: self-check hex pattern mismatches

### Observation / Action

- Fixed preferred HEX constants in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` and `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` so that the documented substitutions (indefinite strings, simple values, zero timestamps, timestamp order) actually differ from the preferred encodings. Prior constants did not contain the exact substrings, causing inequality assertions to fail and unit tests to go red.
- No other changes. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Android CI verify job expected green again. Protocol-review fixtures remain documentation-only.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Overlong-integer and content-type mismatch self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2OverlongIntegerAndContentTypeSelfCheckTest` documenting that closed schemas must reject overlong CBOR integer encodings for protocol version and timestamps, payloads that are text strings instead of maps, content-types that do not match the enrollment artifact context, and untagged COSE_Sign1 arrays.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries preserved.)
