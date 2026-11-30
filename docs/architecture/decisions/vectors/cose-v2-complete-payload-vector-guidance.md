# COSE v2 complete-payload vector guidance (review draft)

- Status: **Documentation support for protocol review — not approved for implementation or production use**
- Profile: draft ADR 0003
- Related: [payload schema proposal](cose-v2-payload-schema-proposal.md), [complete-payload sketches](cose-v2-complete-payload-sketches.md), [Sig_structure sketches](cose-v2-complete-payload-sigstructure-sketches.md), [Sig_structure digests](cose-v2-complete-payload-sigstructure-digests.md), [complete-payload signatures](cose-v2-complete-payload-signatures.md), [complete tagged COSE_Sign1](cose-v2-complete-payload-cose-sign1.md), [primitive KATs 0001–0004](cose-v2-primitive-kat-0001.md), [negative-test outline](cose-v2-negative-test-outline.md)
- Date: 2026-11-30

This note records the concrete steps and acceptance criteria that a second independent implementation must satisfy before complete (non-primitive) payload vectors can be accepted as review evidence. It does **not** freeze schemas, does **not** implement a parser or signer, and does **not** approve the draft profile.

## Purpose

Primitive KATs 0001–0004 already demonstrate deterministic CBOR assembly, key-ID derivation, Sig_structure construction, low-S ECDSA, and tagged COSE_Sign1 for a minimal fixture payload. Complete vectors must additionally exercise the full semantic fields proposed in the payload schema proposal for each of the four artifact contexts.

Concrete deterministic payload encodings under the proposed labels are now available as review sketches in [cose-v2-complete-payload-sketches.md](cose-v2-complete-payload-sketches.md). Matching protected-header, external-AAD, and **exact Sig_structure CBOR encodings** (the full four-element array bytes) are available in [cose-v2-complete-payload-sigstructure-sketches.md](cose-v2-complete-payload-sigstructure-sketches.md). Exact SHA-256 digests of those Sig_structure encodings are published in [cose-v2-complete-payload-sigstructure-digests.md](cose-v2-complete-payload-sigstructure-digests.md). Exact low-S R||S signatures over those digests are published in [cose-v2-complete-payload-signatures.md](cose-v2-complete-payload-signatures.md). Exact complete tagged COSE_Sign1 objects (tag 18) assembled from those values are published in [cose-v2-complete-payload-cose-sign1.md](cose-v2-complete-payload-cose-sign1.md). A second implementation can use those exact bytes, digests, signatures, and complete objects as the starting point when constructing protected headers, Sig_structure, and complete tagged COSE_Sign1 objects.

## Required inputs for a complete vector (per artifact)

A reviewer or second implementation must start from the same public constants and produce byte-identical results for:

1. Deterministic CBOR of the complete payload map (labels, types, and constraints from the schema proposal). The sketches provide ready examples.
2. Protected header map (alg, content type, kid) encoded as a definite bstr.
3. External AAD (domain-separated ASCII + NUL).
4. Sig_structure CBOR (exact hex strings now published in the Sig_structure sketches).
5. SHA-256 digest of the Sig_structure (exact values now published in the digests note).
6. ECDSA signature over that digest using the fixture private scalar 1 (RFC 6979 HMAC-SHA-256 nonce) with S normalized to the low half (exact R||S now published in the signatures note).
7. Complete tagged COSE_Sign1 object (tag 18 + [protected, empty unprotected, payload, signature]) (exact objects now published in the COSE_Sign1 note).

All encodings must use preferred deterministic CBOR (shortest integers, definite lengths, lexicographic map-key order). Any deviation must be rejected.

## Acceptance criteria for an independent vector

An independent second implementation (different language or library from the original fixture generator) must:

- Reproduce the exact byte strings published in the vector document for payload, protected header, Sig_structure, digest, R||S, and complete COSE object.
- Demonstrate that flipping any single bit in payload, protected header, AAD, or signature causes verification failure.
- Demonstrate rejection of high-S (n-s), zero scalars, trailing bytes, non-preferred encodings, and schema violations listed in the negative-test outline.
- Confirm that the nested public key (when present) matches the key-ID derivation formula.

Vectors that only re-encode the existing primitive KATs do not satisfy this gate.

## Non-goals

This guidance does not select final labels, freeze schemas, implement production signing or verification, resolve ADR 0006 expiry policy, or authorize Room v8. Authorization remains fail-closed. Lost device keys must not be replaced. No production COSE, E2EE, or network transport is claimed.

Room schema remains v7. ADR 0006/0008/0012 implementation gates remain closed.
