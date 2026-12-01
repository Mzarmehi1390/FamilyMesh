## 2026-12-01 — Fix COSE sketch negative self-check decoder and expand structural rejections

- Fixed the pure-Kotlin `decodeMap` so array major type (and other non-maps) now correctly throw the expected exception. Added map-in-array and wrong-tag rejection cases. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change and is expected to be green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Expand COSE sketch negative self-checks for schema rejections

- Added pure-Kotlin unit tests that reject extra labels, type mismatches, time-constraint violations, and wrong curve in nested COSE_Key. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Expand COSE sketch negative self-checks for indefinite length and unsupported major types

- Added pure-Kotlin unit tests that reject indefinite-length maps, array major type in place of map, additional overlong integer mutations, and indefinite-length arrays inside tagged COSE_Sign1 objects. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

# FamilyMesh Project Status

Last verified: 2026-12-01
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Branch: `main` (source) / `develop/agent-ready` (docs + fixtures + CI hardening + concurrent receipt-time, opposite-outcome, nonce, isolation, Base64URL, identical-decision, P-256 parser, and reopen durability tests)
Latest repository commit on main: `968b580283b2ce17d0deda83beab4675ec55b845`
Integration candidate: PR #2 head `f47634412bf0f2c9b967a1f55fe6cdf567b79244` (green CI)
Protocol review drafts: ADR 0003 and ADR 0006 (proposals only; not production-approved)

## Overall state

Milestone 1 — Domain and identity is in progress. The Android foundation is
in place and a local manually transferred device-enrollment prototype now
reaches owner-side authenticated-device persistence.

This is not a production-ready messenger. End-to-end message encryption,
peer-to-peer transport, relay, synchronization, revocation, recovery, and
production authorization are not implemented.

## Immediate priority

Complete the Identity & Trusted Enrollment protocol review. Keep authorization
integration and network transport blocked until canonical encoding, key IDs,
signature representation, replay scope, trust ceremony, and recovery/
revocation semantics have been reviewed.

Do not implement Room v8 until ADR 0006/0008/0012 gates are satisfied.
