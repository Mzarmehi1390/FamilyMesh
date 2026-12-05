# COSE v2 complete-payload tagged COSE_Sign1 objects (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [complete-payload signatures](cose-v2-complete-payload-signatures.md), [Sig_structure digests](cose-v2-complete-payload-sigstructure-digests.md), [Sig_structure sketches](cose-v2-complete-payload-sigstructure-sketches.md), [complete-payload sketches](cose-v2-complete-payload-sketches.md), [vector guidance](cose-v2-complete-payload-vector-guidance.md)
- Date: 2026-11-30

This note records the exact tagged COSE_Sign1 objects (CBOR tag 18 + `[protected, {}, payload, signature]`) for each of the four complete payload sketches. Each object is assembled deterministically from the published protected-header encodings, payload encodings, empty unprotected map, and the exact low-S R||S signatures already published in `cose-v2-complete-payload-signatures.md`.

A second implementation that starts from the same payload, protected header, and AAD bytes, produces a matching Sig_structure and digest, and yields a matching complete tagged COSE_Sign1 has satisfied the full cryptographic portion of the complete-payload vector acceptance criteria.

These are **not** production approvals and do **not** freeze schemas.

All values are lowercase hex.

## Exact tagged COSE_Sign1 objects

| Artifact | Tagged COSE_Sign1 (hex) |
| --- | --- |
| Enrollment-proof | `d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a` |
| Initial-owner-trust | `d284585ca301280378336170706c69636174696f6e2f766e642e66616d696c796d6573682e696e697469616c2d6f776e65722d74727573742b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05884a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e061a0000000107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f55840044e09e835bda257ee20dd2e7d259124f0e2513a16c9122ead92c9a7f567ec4251260d2744eff1aa51018ba6f5743aad59cfc43faaf667e99f2fcf149737657d` |
| Owner-decision | `d2845857a3012803782e6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05865a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f564544081a0000000358408699aca554b78b5f64c9ba907c67bf735c74c6b3f17b6660d2446468dbfee5154e3c68af4aa37a222f302d5370dec3f21ea1ea99520aa30c347a708e65fa4896` |
| Applicant-acceptance | `d284585da301280378346170706c69636174696f6e2f766e642e66616d696c796d6573682e6170706c6963616e742d616363657074616e63652b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea0589da6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5061a0000000458404ec3177ea02bc380e485e13c19c0d428759faeaecbc8ff29f266c5e1b854f3437eb8861c63d3432a2dd5d38f80e858b46ecf788122e9dfaa6a5bc2ad5b594b6d` |

## Notes

- Each object is the CBOR encoding of tag 18 applied to a four-element array: protected header bstr, empty unprotected map (`a0`), payload bstr, and 64-byte R||S signature bstr.
- Protected headers and payloads match the sketches exactly; signatures match the published low-S values.
- These complete objects do not freeze schemas, select expiry policy, implement a production signer or parser, or resolve ADR 0006.
- Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.
- Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
