# COSE v2 negative-test outline (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [payload schema proposal](cose-v2-payload-schema-proposal.md), [low-S conversion notes](cose-v2-low-s-signature-conversion-review.md), [complete-payload sketches](cose-v2-complete-payload-sketches.md), [Sig_structure sketches](cose-v2-complete-payload-sigstructure-sketches.md), [Sig_structure digests](cose-v2-complete-payload-sigstructure-digests.md), primitive KATs 0001–0004
- Date: 2026-12-01 (expanded with executable self-checks for selected schema rejections)

**Note (2026-12-06):** Pure-Kotlin unit tests in `CoseV2OverlongIntegerAndContentTypeSelfCheckTest` now document that overlong CBOR integer encodings for protocol version and timestamps, payloads encoded as text strings instead of maps, content-types that do not match the enrollment artifact context, and untagged COSE_Sign1 arrays produce different encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2OutcomeMutationAndNestedTypeSelfCheckTest` now document that owner-decision outcome mutations (APPROVED vs REJECTED), nested public keys encoded as bstr instead of maps, non-integer timestamps, and exact-owner-decision values that are not valid COSE_Sign1 objects produce different encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2IndefiniteLengthAndSignatureTypeSelfCheckTest` now document that indefinite-length maps, signatures encoded as integers, protected headers that are not byte strings, and COSE_Sign1 arrays with extra elements produce different encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2LongSignatureWrongTagAndPayloadTypeSelfCheckTest` now document that signatures longer than 64 bytes, objects that do not use tag 18, payloads that are not maps, zero timestamps, and trailing bytes after a complete COSE_Sign1 produce different encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2DuplicateLabelAndMissingTimeSelfCheckTest` now document that duplicate map labels produce non-canonical encodings a closed schema must reject, that enrollment-proof sketches missing the created-at-ms label produce smaller encodings, and that non-positive timestamps differ from preferred positive encodings. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2NestedKeyAndRangeSelfCheckTest` now document that nested COSE_Key must use kty=EC2 and crv=P-256, that empty roles produce smaller encodings a closed schema must reject, that protocol version must be in the allowed range, and that missing nested kty produces a smaller map. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2EmptyFieldAndNestedStructureSelfCheckTest` now document that empty request-id and family-id produce smaller encodings a closed schema must reject, that nested COSE_Key maps must use definite preferred encoding (not indefinite), that missing nested y-coordinates produce smaller encodings, and that request-id must match across enrollment-proof and owner-decision under the proposed binding rules. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-05):** Pure-Kotlin unit tests in `CoseV2ArtifactTypeAndCoordinateSelfCheckTest` now document that enrollment-proof artifact-type must match the expected context, that nested COSE_Key coordinates must be exactly 32-byte bstrs (not shorter or tstr), that empty outcomes and roles outside the allowed set produce different encodings a closed schema must reject, and that overlong length encodings differ from preferred CBOR. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-04):** Pure-Kotlin unit tests in `CoseV2LengthTypeAndHighSSelfCheckTest` now document that high-S complements for KAT 0003 and 0004 differ from published low-S values, that nonce and key-id must be exactly 32 bytes, that role must be tstr (not integer), that outcome must be tstr (not bstr), that protocol version must use preferred short encoding, and that extra top-level labels produce larger encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier or low-S conversion.

**Note (2026-12-04):** Pure-Kotlin unit tests in `CoseV2OversizeAndMapOrderSelfCheckTest` now document that an enrollment-proof request-id of 257 UTF-8 bytes and a nested COSE_Key with an extra label produce strictly larger encodings a closed schema must reject, that a non-lexicographic map-key order differs from the published preferred encoding, and that an exact-owner-decision bstr longer than 4096 bytes would exceed the proposed limit. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-04):** Pure-Kotlin unit tests in `CoseV2MissingRequiredLabelSelfCheckTest` now document that applicant-acceptance sketches missing the exact-owner-decision bstr (label 3) and initial-owner-trust sketches missing the owner-public-key map (label 7) produce strictly smaller encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

**Note (2026-12-04):** Pure-Kotlin unit tests in `CoseV2HighSAndSchemaNegativeSelfCheckTest` now document that high-S (`n - s`) complements differ from the published low-S values in the low-S review notes, and that owner-decision sketches missing the outcome label produce smaller encodings a closed schema must reject. These strengthen review fixtures but do not freeze schemas or claim a production verifier or low-S conversion.

**Note (2026-12-03):** Pure-Kotlin unit tests in `CoseV2SketchNegativeSelfCheckTest` now also reject zero-R and zero-S signature components, missing required nonce label on enrollment-proof sketches, and kid mismatch in protected headers. These strengthen review fixtures but do not freeze schemas or claim a production verifier.

This outline collects concrete, paste-ready rejection cases that a future fail-closed COSE v2 parser/verifier must reject. It does **not** implement a parser, does **not** add executable tests beyond the pure-Kotlin self-checks already present for selected cases, and does **not** approve the draft profile.

**Note (2026-12-02):** Pure-Kotlin unit tests in `CoseV2SketchNegativeSelfCheckTest` now also reject empty exact-owner-decision bstr, created-at-ms as tstr, and oversize role (>16 bytes), in addition to prior cases. These strengthen review fixtures but do not freeze schemas.

**Note (2026-12-02):** Pure-Kotlin unit tests in `CoseV2SketchNegativeSelfCheckTest` now also reject duplicate map keys, negative created-at-ms, nonce encoded as tstr, outcome encoded as uint, non-empty unprotected headers, and non-bstr signatures. These strengthen review fixtures but do not freeze schemas.

**Note (2026-12-01):** Pure-Kotlin unit tests in `CoseV2SketchNegativeSelfCheckTest` now exercise selected schema-rejection cases (extra labels, role type mismatch, expires-at equal to created-at, wrong curve in nested COSE_Key) against the published complete-payload sketches. These strengthen review fixtures but do not freeze schemas.

All examples are derived from the existing primitive KATs, the complete-payload sketches, or the review-only payload schema proposal. Hex is lowercase and separator-free.

## Concrete mutations from primitive KATs (all four contexts)

These mutations apply to the complete tagged COSE_Sign1 objects in KATs 0001–0004. A future verifier must reject each before or during cryptographic verification.

### Payload bit-flip (all KATs)

Original minimal payload (all KATs): `a30102020103436b6174`

Flip the last byte of the payload (`74` → `75`) and reassemble the COSE object. Verification must fail.

### Trailing bytes after COSE object (all KATs)

Append a single extra `00` byte after the complete tagged COSE_Sign1. The parser must reject trailing data. (Executable self-check now present.)

### Zero-R (all KATs) (Executable self-check now present.)

Replace the 32-byte R component of the signature with 32 zero bytes while keeping S unchanged. Reject before or during verification (R must be in `1 .. n-1`).

### Kid mismatch (all KATs) (Executable self-check now present.)

Original kid (protected header, all KATs):
```
aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

Mutated (last byte `6e` → `6f`):
```
aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6f
```

Accepting the mutated protected header with the original COSE_Key must fail key-ID binding.

## Concrete mutations from complete-payload sketches

These mutations are derived from the deterministic payload encodings in `cose-v2-complete-payload-sketches.md`. A future fail-closed parser must reject each before signature verification.

### Enrollment-proof payload bit-flip

Original payload (sketches):
```
a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001
```

Flip the last byte of the nonce (`01` → `02`):
```
a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000002
```

### Missing required label (enrollment-proof) (Executable self-check now present.)

Reduce map count from 9 to 8 and omit the nonce label/value. The resulting encoding must be rejected as missing label 9.

### Extra label (enrollment-proof)

Append label 10 with any value after the nonce. The closed schema must reject the unknown label. (Executable self-check now present.)

### Owner-decision outcome mutation (Executable self-check now present.)

Original outcome tstr "APPROVED":
```
a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803
```

Change to "REJECTED" (must be treated as a different artifact; verification of a signature over the original must fail).

### Time constraint violation (enrollment-proof)

Set expires-at-ms equal to created-at-ms. Must reject. (Executable self-check now present.)

### Nested COSE_Key wrong curve (initial-owner-trust)

Change the nested crv from `01` to `02`. Must reject under the P-256-only rule. (Executable self-check now present.)

## Cross-KAT AAD / content-type binding

Using the Sig_structure or protected header from one KAT with the AAD or content type of another must fail.

Example pairs (must reject):

- KAT 0001 protected header + KAT 0002 external AAD
- KAT 0002 protected header + KAT 0003 external AAD
- KAT 0003 protected header + KAT 0004 external AAD
- KAT 0004 protected header + KAT 0001 external AAD

## Non-preferred encodings, zero scalars, indefinite lengths

- Integer 2 encoded as `19 0002` (overlong) instead of `02` (Executable self-check now present.)
- Map length encoded as indefinite (`bf … ff`) instead of definite (Executable self-check now present.)
- Zero R or zero S in the 64-byte signature
- High-S values from the low-S review notes (replace low-S with `n - s` for any KAT) (Executable self-check documenting difference now present for all four KATs.)

## Duplicate-key and non-deterministic map sketches

- Payload map with duplicate label 1: `a2 01 02 01 03 …` (must reject) (Executable self-check now present.)
- Protected header map with keys not in lexicographic order (Executable self-check documenting difference now present.)
- Nested COSE_Key map with extra or reordered labels (Executable self-check for extra label now present.)

## Schema-derived rejection sketches (from payload schema proposal)

These apply once the review-only schemas in `cose-v2-payload-schema-proposal.md` are under discussion. All must fail closed.

### Missing required labels

- Enrollment proof missing label 9 (nonce) (executable self-check now present)
- Owner decision missing label 7 (outcome) (executable self-check now present)
- Applicant acceptance missing label 3 (exact-owner-decision) (executable self-check now present)
- Initial-owner trust missing label 7 (owner-public-key) (executable self-check now present)

### Over-limit tstr

- request-id or family-id of 257 UTF-8 bytes (Executable self-check now present.)
- requested-role longer than 16 bytes or not one of the allowed values (Executable self-check for oversize now present.)

### Type mismatches

- protocol-version as tstr instead of uint
- nonce as tstr instead of bstr (executable self-check now present)
- outcome as uint instead of tstr (executable self-check now present)
- outcome as bstr instead of tstr (executable self-check now present)
- public-key as bstr instead of map (executable self-check now present)
- requested-role as uint instead of tstr (executable self-check now present)
- created-at-ms as tstr instead of uint (executable self-check now present)
- key-id / nonce of length other than 32 bytes (executable self-check now present)

### Extra labels

- Any label outside the proposed set for that artifact (e.g. label 10 in enrollment proof)

### Time constraints

- expires-at-ms ≤ created-at-ms
- negative time values (executable self-check now present)
- non-integer time (executable self-check now present)
- zero timestamps (executable self-check now present)

### Wrong curve

- Nested COSE_Key with crv other than 1 (P-256)
- kty other than 2

### Empty / oversize nested decision

- exact-owner-decision bstr of length 0 (executable self-check now present)
- exact-owner-decision bstr longer than 4096 bytes (Executable self-check documenting larger encoding now present.)
- nested decision that does not itself verify as a valid owner-decision COSE_Sign1 (executable self-check documenting different encoding now present)

## Additional conversion / low-S cases

See `cose-v2-low-s-signature-conversion-review.md` for concrete high-S complements and invalid DER examples. All must be rejected. Executable self-checks now document that the published high-S complements differ from the low-S values for all four KATs.

## Non-goals

This outline does not freeze schemas, implement a parser, select expiry policy, or authorize Room v8. Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.

Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
