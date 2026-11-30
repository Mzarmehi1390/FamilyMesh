## 2026-11-30 — Harden emulator instrumentation against system crashes

- Raised API 31 AVD memory from 2048 to 3072 MiB, increased boot timeout, and expanded the single-command retry from 2 to 3 attempts with `adb kill-server` / `start-server` settle time between tries.
- Bumped checkout and setup-java to v5 (Node 24 compatible) while keeping the reactivecircus emulator runner and GPU-off flags.
- Cache key bumped to v3 so a fresh AVD can be populated under the new resource limits.
- No application, Room schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Exact complete tagged COSE_Sign1 for complete-payload sketches

- Published exact complete tagged COSE_Sign1 (tag 18) byte strings for the four complete payload sketches in `cose-v2-complete-payload-cose-sign1.md`.
- Updated the complete-payload vector guidance to point at the complete objects as full cryptographic targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Exact low-S R||S signatures for complete-payload digests

- Published exact low-S R||S (64-byte) signatures over the four Sig_structure digests in `cose-v2-complete-payload-signatures.md`.
- Updated the complete-payload vector guidance to point at the signatures as cryptographic targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Exact SHA-256 digests for complete-payload Sig_structures

- Published exact SHA-256 digests of the four deterministic Sig_structure CBOR encodings in `cose-v2-complete-payload-sigstructure-digests.md`.
- Updated the complete-payload vector guidance to point at the digests as non-cryptographic targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Exact Sig_structure CBOR encodings for complete-payload sketches

- Published the deterministic four-element Sig_structure CBOR byte strings for each of the four complete payload encodings in `cose-v2-complete-payload-sigstructure-sketches.md`.
- Updated the complete-payload vector guidance to point at the exact encodings as non-signature targets for independent second implementations.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-11-30
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the hardened emulator job (higher memory + 3-attempt adb-restart retry) stays green on the new CI branch. Continue protocol-review support (exact complete tagged COSE_Sign1 targets already published) and storage instrumentation gaps without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
