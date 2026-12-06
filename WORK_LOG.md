## 2026-12-06 — Indefinite-string and simple-value self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` documenting that closed schemas must reject indefinite-length text/byte strings and simple values (true/null) where preferred definite CBOR encodings are required in enrollment sketches.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-06 — Signature length and timestamp order self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` documenting that closed schemas must reject COSE signatures that are not exactly 64 bytes and timestamps that are non-positive or that violate simple ordering constraints in enrollment sketches.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-05 — Nonce cross-binding and key-id mismatch self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2NonceCrossBindingAndKeyIdMismatchSelfCheckTest` documenting that closed schemas must reject nonce values that do not match across nested enrollment artifacts and key identifiers that do not correspond to the signed public key.
- Updated HANDOVER, PROJECT_STATUS, docs/HANDOFF, and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier. Next Android CI verify job expected green.

### Next

- Continue protocol-review support (additional schema-rejection cases, high-S policy fixtures) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

(Previous entries from earlier commits preserved in repository history.)
