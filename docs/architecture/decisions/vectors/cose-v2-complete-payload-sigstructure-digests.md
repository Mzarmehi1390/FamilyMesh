# COSE v2 complete-payload Sig_structure digests (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [Sig_structure sketches](cose-v2-complete-payload-sigstructure-sketches.md), [complete-payload sketches](cose-v2-complete-payload-sketches.md), [vector guidance](cose-v2-complete-payload-vector-guidance.md)
- Date: 2026-11-30

This note records the exact SHA-256 digests of the four deterministic Sig_structure CBOR encodings published in `cose-v2-complete-payload-sigstructure-sketches.md`. A second implementation that produces a matching digest from the published payload / protected-header / AAD bytes has satisfied the non-cryptographic portion of the complete-payload vector acceptance criteria. The digest is then signed with the fixture scalar under the low-S rule.

These digests are **not** signatures and do **not** approve the draft profile.

All values are lowercase hex.

## Exact digests

| Artifact | Sig_structure length (bytes) | SHA-256 |
| --- | --- | --- |
| Enrollment-proof | 242 | `63c235227c78d7a0cfd9e2f0d5202a58ee880025942bb7c2f3ca91d259847e12` |
| Initial-owner-trust | 274 | `9f3612224d7e040859522c5ac19196c936d742852f682318167b5aef9d89001d` |
| Owner-decision | 234 | `9588f6bcffe387882543e3ba2dd3680bf1293b9b7790226e8fe0cf8246d1f2ee` |
| Applicant-acceptance | 302 | `808230ff126b5ad23f8e098e7913fe3c6bf9f7f8d938168974cd8eede83f38dd` |

## Notes

- Digests were computed over the exact CBOR byte strings listed in the Sig_structure sketches (preferred deterministic encoding only).
- Any non-preferred length encoding, map-key reordering, or trailing data must produce a different digest and must be rejected by a future fail-closed parser.
- These values do not freeze schemas, select expiry policy, implement signing, or resolve ADR 0006.
- Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.
- Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
