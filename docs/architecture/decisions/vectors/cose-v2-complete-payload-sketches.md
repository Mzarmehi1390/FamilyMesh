# COSE v2 complete-payload CBOR sketches (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [payload schema proposal](cose-v2-payload-schema-proposal.md), [complete-payload vector guidance](cose-v2-complete-payload-vector-guidance.md), [negative-test outline](cose-v2-negative-test-outline.md)
- Date: 2026-12-01 (corrected preferred encodings)

This note provides self-contained deterministic CBOR encodings of the four proposed artifact payloads using the candidate labels and constraints from the payload schema proposal. The values are small and illustrative. They are **not** complete signed COSE_Sign1 objects, **not** known-answer vectors, and **not** schema freezes.

All encodings use preferred deterministic CBOR (shortest integers, definite lengths, lexicographic map-key order). Reviewers can expand these into full vectors once labels are accepted and a second implementation is available.

**Correction (2026-12-01):** Earlier drafts used overlong 4-byte encodings (`1a0000000N`) for the small timestamp integers. These have been corrected to the shortest preferred form (single byte). Dependent complete tagged COSE_Sign1 objects that embed the previous encodings remain published for reference; their signatures cover the prior payloads and will need recomputation if preferred payloads are adopted for signed vectors.

Key material reuses the public P-256 generator point and key ID from the primitive KATs for consistency. Times and identifiers are toy values.

Nested COSE_Key maps use the standard labels from RFC 8152 / RFC 9053: 1 = kty, -1 = crv, -2 = x, -3 = y. In preferred CBOR the negative labels encode as single bytes 0x20 (-1), 0x21 (-2) and 0x22 (-3).

## 1. Enrollment-proof payload (artifact-type 1)

Candidate labels and types as proposed.

```
a9          # map(9)
   01 02    # 1: protocol-version = 2
   02 01    # 2: artifact-type = 1
   03 63 72 71 31  # 3: tstr "rq1"
   04 63 66 6d 31  # 4: tstr "fm1"
   05 58 20 aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e  # 5: 32-byte applicant-key-id
   06 66 4d 45 4d 42 45 52  # 6: tstr "MEMBER"
   07 01    # 7: created-at-ms = 1 (preferred)
   08 02    # 8: expires-at-ms = 2 (preferred)
   09 58 20 0000000000000000000000000000000000000000000000000000000000000001  # 9: 32-byte nonce
```

Concatenated hex (lowercase, no separators):

```
a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001
```

## 2. Initial-owner-trust payload (artifact-type 2)

```
a7          # map(7)
   01 02    # 1: 2
   02 02    # 2: 2
   03 63 66 6d 31  # 3: tstr "fm1"
   04 63 6f 77 31  # 4: tstr "ow1"
   05 58 20 aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e  # 5: owner-key-id
   06 01    # 6: established-at-ms = 1 (preferred)
   07 a4    # 7: nested COSE_Key map(4)
      01 02 # 1 (kty): 2 (EC2)
      20 01 # -1 (crv): 1 (P-256)
      21 58 20 6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296  # -2 (x)
      22 58 20 4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5  # -3 (y)
```

Concatenated hex:

```
a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5
```

## 3. Owner-decision payload (artifact-type 3)

```
a8          # map(8)
   01 02    # 1: 2
   02 03    # 2: 3
   03 63 66 6d 31  # 3: tstr "fm1"
   04 63 72 71 31  # 4: tstr "rq1"
   05 58 20 aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e  # 5: applicant-key-id
   06 58 20 aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e  # 6: owner-key-id (illustrative same)
   07 68 41 50 50 52 4f 56 45 44  # 7: tstr "APPROVED"
   08 03    # 8: decided-at-ms = 3 (preferred)
```

Concatenated hex:

```
a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803
```

## 4. Applicant-acceptance payload (artifact-type 4)

The nested exact-owner-decision is shown as a short illustrative bstr. In a real vector it would be the complete tagged COSE_Sign1 of an approved owner decision.

```
a6          # map(6)
   01 02    # 1: 2
   02 04    # 2: 4
   03 58 20 0000000000000000000000000000000000000000000000000000000000000001  # 3: illustrative 32-byte exact-decision bstr
   04 58 20 aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e  # 4: applicant-key-id
   05 a4    # 5: nested COSE_Key
      01 02 # 1 (kty): 2
      20 01 # -1 (crv): 1
      21 58 20 6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296  # -2 (x)
      22 58 20 4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5  # -3 (y)
   06 04    # 6: accepted-at-ms = 4 (preferred)
```

Concatenated hex:

```
a6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f50604
```

## Notes for independent vectors

A second implementation can use these payload encodings as the starting payload bytes when constructing full Sig_structure and COSE_Sign1 objects under the guidance in `cose-v2-complete-payload-vector-guidance.md`. Any deviation in encoding, label order, or type must be rejected.

These sketches do not select final labels, freeze schemas, implement signing, or resolve ADR 0006. Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.

Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
