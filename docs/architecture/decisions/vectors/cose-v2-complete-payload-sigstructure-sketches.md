# COSE v2 complete-payload Sig_structure sketches (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [complete-payload sketches](cose-v2-complete-payload-sketches.md), [complete-payload vector guidance](cose-v2-complete-payload-vector-guidance.md), [negative-test outline](cose-v2-negative-test-outline.md), primitive KATs 0001–0004
- Date: 2026-11-30

This note records the deterministic non-signature assembly (protected header, external AAD, and Sig_structure) for each of the four complete payload sketches. It reuses the exact protected-header encodings and external AAD strings already published in the matching primitive KATs so that a second implementation can start from known constants.

These are **not** complete signed vectors. The signature field is intentionally omitted. They exist only to give independent implementations exact byte targets for the Sig_structure that must be produced before ECDSA is applied.

All encodings use preferred deterministic CBOR. Any deviation in map-key order, integer width, or length encoding must be rejected.

## Shared constants (from primitive KATs)

- Key ID (all): `aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e`
- COSE_Key (all): see any primitive KAT
- Private scalar for future signature generation (fixture only): `01` (never for real use)

## 1. Enrollment-proof (artifact-type 1)

Payload (from sketches):
```
a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001
```

Protected header (identical to KAT 0001):
```
a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

External AAD (identical to KAT 0001):
```
46616d696c794d6573682d456e726f6c6c6d656e7450726f6f662d763200
```

Exact Sig_structure CBOR (`["Signature1", protected-bstr, aad-bstr, payload-bstr]`):
```
846a5369676e6174757265315859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e581e46616d696c794d6573682d456e726f6c6c6d656e7450726f6f662d7632005869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001
```

## 2. Initial-owner-trust (artifact-type 2)

Payload (from sketches):
```
a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e061a0000000107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5
```

Protected header (identical to KAT 0004):
```
a301280378336170706c69636174696f6e2f766e642e66616d696c796d6573682e696e697469616c2d6f776e65722d74727573742b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

External AAD (identical to KAT 0004):
```
46616d696c794d6573682d496e697469616c4f776e657254727573742d763200
```

Exact Sig_structure CBOR:
```
846a5369676e617475726531585ca301280378336170706c69636174696f6e2f766e642e66616d696c796d6573682e696e697469616c2d6f776e65722d74727573742b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e582046616d696c794d6573682d496e697469616c4f776e657254727573742d7632005884a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e061a0000000107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5
```

## 3. Owner-decision (artifact-type 3)

Payload (from sketches):
```
a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f564544081a00000003
```

Protected header (identical to KAT 0002):
```
a3012803782e6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

External AAD (identical to KAT 0002):
```
46616d696c794d6573682d4f776e65724465636973696f6e2d763200
```

Exact Sig_structure CBOR:
```
846a5369676e6174757265315857a3012803782e6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e581c46616d696c794d6573682d4f776e65724465636973696f6e2d7632005865a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f564544081a00000003
```

## 4. Applicant-acceptance (artifact-type 4)

Payload (from sketches; nested decision is illustrative short bstr):
```
a6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5061a00000004
```

Protected header (identical to KAT 0003):
```
a301280378346170706c69636174696f6e2f766e642e66616d696c796d6573682e6170706c6963616e742d616363657074616e63652b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e
```

External AAD (identical to KAT 0003):
```
46616d696c794d6573682d4170706c6963616e74416363657074616e63652d763200
```

Exact Sig_structure CBOR:
```
846a5369676e617475726531585da301280378346170706c69636174696f6e2f766e642e66616d696c796d6573682e6170706c6963616e742d616363657074616e63652b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e582246616d696c794d6573682d4170706c6963616e74416363657074616e63652d763200589da6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5061a00000004
```

## Notes for independent vectors

A second implementation that starts from these exact payload, protected-header, and AAD bytes and produces a matching Sig_structure (the hex strings above) will have satisfied the non-cryptographic portion of the complete-payload vector acceptance criteria in `cose-v2-complete-payload-vector-guidance.md`. The resulting SHA-256 digest is then signed with the fixture scalar under the low-S rule.

Cross-binding tests remain mandatory: any mix of protected header from one artifact with AAD or payload from another must fail verification.

These sketches do not select final labels, freeze schemas, implement signing, or resolve ADR 0006. Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.

Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
