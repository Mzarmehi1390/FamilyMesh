# COSE v2 negative-test outline (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [payload schema proposal](cose-v2-payload-schema-proposal.md), [low-S conversion notes](cose-v2-low-s-signature-conversion-review.md), primitive KATs 0001–0004
- Date: 2026-11-30 (restored and expanded after corruption)

This outline collects concrete, paste-ready rejection cases that a future fail-closed COSE v2 parser/verifier must reject. It does **not** implement a parser, does **not** add executable tests, and does **not** approve the draft profile.

All examples are derived from the existing primitive KATs or the review-only payload schema proposal. Hex is lowercase and separator-free.

## Concrete mutations from primitive KATs (all four contexts)

These mutations apply to the complete tagged COSE_Sign1 objects in KATs 0001–0004. A future verifier must reject each before or during cryptographic verification.

### Payload bit-flip (all KATs)

Original minimal payload (all KATs): `a30102020103436b6174`

Flip the last byte of the payload (`74` → `75`) and reassemble the COSE object. Verification must fail.

### Trailing bytes after COSE object (all KATs)

Append a single extra `00` byte after the complete tagged COSE_Sign1. The parser must reject trailing data.

### Zero-R (all KATs)

Replace the 32-byte R component of the signature with 32 zero bytes while keeping S unchanged. Reject before or during verification (R must be in `1 .. n-1`).

### Kid mismatch (all KATs)

Original kid (protected header, all KATs):
```
aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

Mutated (last byte `6e` → `6f`):
```
aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6f
```

Accepting the mutated protected header with the original COSE_Key must fail key-ID binding.

## Cross-KAT AAD / content-type binding

Using the Sig_structure or protected header from one KAT with the AAD or content type of another must fail.

Example pairs (must reject):

- KAT 0001 protected header + KAT 0002 external AAD
- KAT 0002 protected header + KAT 0003 external AAD
- KAT 0003 protected header + KAT 0004 external AAD
- KAT 0004 protected header + KAT 0001 external AAD

## Non-preferred encodings, zero scalars, indefinite lengths

- Integer 2 encoded as `19 0002` (overlong) instead of `02`
- Map length encoded as indefinite (`bf … ff`) instead of definite
- Zero R or zero S in the 64-byte signature
- High-S values from the low-S review notes (replace low-S with `n - s` for any KAT)

## Duplicate-key and non-deterministic map sketches

- Payload map with duplicate label 1: `a2 01 02 01 03 …` (must reject)
- Protected header map with keys not in lexicographic order
- Nested COSE_Key map with extra or reordered labels

## Schema-derived rejection sketches (from payload schema proposal)

These apply once the review-only schemas in `cose-v2-payload-schema-proposal.md` are under discussion. All must fail closed.

### Missing required labels

- Enrollment proof missing label 9 (nonce)
- Owner decision missing label 7 (outcome)
- Applicant acceptance missing label 3 (exact-owner-decision)
- Initial-owner trust missing label 7 (owner-public-key)

### Over-limit tstr

- request-id or family-id of 257 UTF-8 bytes
- requested-role longer than 16 bytes or not one of the allowed values

### Type mismatches

- protocol-version as tstr instead of uint
- nonce as tstr instead of bstr
- outcome as uint instead of tstr
- public-key as bstr instead of map

### Extra labels

- Any label outside the proposed set for that artifact (e.g. label 10 in enrollment proof)

### Time constraints

- expires-at-ms ≤ created-at-ms
- negative time values
- non-integer time

### Wrong curve

- Nested COSE_Key with crv other than 1 (P-256)
- kty other than 2

### Empty / oversize nested decision

- exact-owner-decision bstr of length 0
- exact-owner-decision bstr longer than 4096 bytes
- nested decision that does not itself verify as a valid owner-decision COSE_Sign1

## Additional conversion / low-S cases

See `cose-v2-low-s-signature-conversion-review.md` for concrete high-S complements and invalid DER examples. All must be rejected.

## Non-goals

This outline does not freeze schemas, implement a parser, select expiry policy, or authorize Room v8. Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.

Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
