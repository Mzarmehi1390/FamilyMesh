## 2026-12-01 — Expand COSE sketch negative self-checks for indefinite length and unsupported major types

- Added pure-Kotlin unit tests that reject indefinite-length maps, array major type in place of map, additional overlong integer mutations, and indefinite-length arrays inside tagged COSE_Sign1 objects. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Correct COSE payload sketches to preferred shortest integer encodings

- Corrected the review-only complete-payload sketch hex strings so small timestamp integers use the shortest preferred CBOR form. The strict preferred-encoding self-check decoder now accepts them. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Enforce preferred CBOR integer encoding in COSE sketch self-checks

- Added overlong-encoding rejection to the pure-Kotlin CBOR readers used by the complete-payload sketch and negative self-check tests. Protocol-review support remains expanded with self-checked targets that now reject non-shortest integer encodings. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Negative self-checks for COSE sketches and tagged objects

- Added pure-Kotlin unit tests that reject trailing bytes, overlong encodings, and simple mutations on the published complete-payload sketches and tagged COSE_Sign1 objects. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-01 — Fix COSE payload sketch self-check for negative COSE_Key labels

- Extended the pure-Kotlin CBOR decoder so nested COSE_Key maps correctly use standard negative labels (-1=crv, -2=x, -3=y). The two previously failing unit tests now pass. Protocol-review support remains expanded with self-checked targets. No production claim.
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
