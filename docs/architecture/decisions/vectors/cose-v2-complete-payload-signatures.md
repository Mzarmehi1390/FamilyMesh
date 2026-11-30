# COSE v2 complete-payload signatures (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [Sig_structure digests](cose-v2-complete-payload-sigstructure-digests.md), [Sig_structure sketches](cose-v2-complete-payload-sigstructure-sketches.md), [complete-payload sketches](cose-v2-complete-payload-sketches.md), [vector guidance](cose-v2-complete-payload-vector-guidance.md)
- Date: 2026-11-30

This note records the exact low-S ECDSA signatures (fixed-width 32-byte R || S) over the four SHA-256 digests of the deterministic Sig_structure CBOR encodings published in `cose-v2-complete-payload-sigstructure-digests.md`.

Signatures were generated with the fixture private scalar `1` (public constant; never for real use), RFC 6979 HMAC-SHA-256 nonce derivation, and S normalized to the low half of the P-256 order. A second implementation that produces matching R||S from the published digests has satisfied the cryptographic portion of the complete-payload vector acceptance criteria.

These are **not** complete tagged COSE_Sign1 objects and do **not** approve the draft profile.

All values are lowercase hex.

## Exact signatures

| Artifact | Digest (SHA-256) | R || S (64 bytes) |
| --- | --- | --- |
| Enrollment-proof | `63c235227c78d7a0cfd9e2f0d5202a58ee880025942bb7c2f3ca91d259847e12` | `320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a` |
| Initial-owner-trust | `9f3612224d7e040859522c5ac19196c936d742852f682318167b5aef9d89001d` | `044e09e835bda257ee20dd2e7d259124f0e2513a16c9122ead92c9a7f567ec4251260d2744eff1aa51018ba6f5743aad59cfc43faaf667e99f2fcf149737657d` |
| Owner-decision | `9588f6bcffe387882543e3ba2dd3680bf1293b9b7790226e8fe0cf8246d1f2ee` | `8699aca554b78b5f64c9ba907c67bf735c74c6b3f17b6660d2446468dbfee5154e3c68af4aa37a222f302d5370dec3f21ea1ea99520aa30c347a708e65fa4896` |
| Applicant-acceptance | `808230ff126b5ad23f8e098e7913fe3c6bf9f7f8d938168974cd8eede83f38dd` | `4ec3177ea02bc380e485e13c19c0d428759faeaecbc8ff29f266c5e1b854f3437eb8861c63d3432a2dd5d38f80e858b46ecf788122e9dfaa6a5bc2ad5b594b6d` |

## Notes

- R and S are fixed-width 32-byte unsigned big-endian scalars. The COSE signature is exactly the 64-byte concatenation R||S.
- S values are already normalized to the low half (`s <= n/2`). High-S complements can be constructed as `n - s` for negative tests.
- These signatures do not freeze schemas, select expiry policy, implement a production signer, or resolve ADR 0006.
- Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.
- Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
