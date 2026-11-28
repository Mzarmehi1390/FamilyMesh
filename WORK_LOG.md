# FamilyMesh Work Log

## 2026-11-28 — Expanded CanonicalBase64Url tests and missing-field/oversized examples

### Observation / Action

- CanonicalBase64Url tests covered internal whitespace and alphabet issues but not leading/trailing whitespace or control characters.
- Negative-test outline lacked concrete examples for missing required payload fields and oversized identifiers.
- Added unit tests for leading/trailing whitespace, control characters, and mixed sequences; expanded the outline with pasteable missing-field and oversized examples.
- Documentation and test-only. No runtime codec, schema, cryptographic implementation, or authorization changes.

### Impact

- Fail-closed Base64URL boundary has stronger unit coverage; reviewers have additional concrete rejection cases for schema constraints without any claim of parser implementation or profile approval.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (refine schema with feedback, complete positive vectors once labels discussed, additional corpus details).
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-28 — Concrete trailing-bytes and indefinite-length mutation examples

### Observation / Action

- Negative-test outline described trailing bytes and indefinite length but lacked pasteable concrete sequences derived from a full KAT object.
- Added exact byte sequences (complete tagged COSE_Sign1 from KAT 0001 with trailing `00`, and an indefinite-length bstr prefix) to the outline.
- Documentation-only. No runtime codec, schema, cryptographic implementation, or authorization changes.

### Impact

- Reviewers have pasteable rejection cases for trailing data and indefinite-length encodings without any claim of parser implementation or profile approval.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (refine schema with feedback, complete positive vectors once labels discussed, additional corpus details).
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-28 — Expanded payload encoding sketches and concrete negative/DER cases

### Observation / Action

- Payload schema proposal had an encoding sketch only for the enrollment-proof payload; negative-test outline and low-S notes lacked concrete non-preferred integer and minimal invalid DER examples.
- Added deterministic CBOR encoding sketches for the remaining three artifact payloads, concrete non-preferred integer encoding and zero-scalar rejection examples to the negative-test outline, and minimal invalid DER byte sequences to the low-S conversion notes.
- Documentation-only. No runtime codec, schema, cryptographic implementation, or authorization changes.

### Impact

- Reviewers have pasteable sketches for all four payloads and additional concrete rejection cases for deterministic CBOR and DER conversion without any claim of parser implementation or profile approval.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (refine schema with feedback, complete positive vectors once labels discussed, additional corpus details).
- Keep v8 implementation blocked pending ADR gates.

---

## 2026-11-28 — Full high-S complements and CanonicalBase64Url test hardening

### Observation / Action

- Concrete high-S values were available only for KAT 0001 and 0002; CanonicalBase64Url tests lacked coverage for internal whitespace and standard Base64 alphabet characters.
- Added explicit `n - s` high-S complements for KAT 0003 and KAT 0004 to the low-S conversion review notes, noted full coverage in the negative-test outline, and expanded the unit tests with internal-whitespace and standard-Base64 rejection cases.
- Documentation and test-only. No runtime codec, schema, cryptographic implementation, or authorization changes.

### Impact

- Reviewers have pasteable high-S values for every primitive KAT; existing Base64URL fail-closed boundary has slightly stronger unit coverage.
- Room remains v7; ADR 0006/0008/0012 implementation gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (refine schema with feedback, complete positive vectors once labels discussed, additional corpus details).
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries preserved in full history; this is the latest engineering log entry.)
