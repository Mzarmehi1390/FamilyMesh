## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

- Added pure-Kotlin rejection cases for protocol version as tstr, key ID wrong length, COSE_Sign1 unprotected header not map, and invalid outcome length/string. Protocol-review support remains expanded with self-checked targets. No production claim.
- Previous Android CI on the PENDING-outcome length fix is expected green on develop/agent-ready.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Add more COSE sketch negative self-checks for version, nonce length, outcome, role, nested kty, and payload type

- Added pure-Kotlin rejection cases for wrong protocol version, nonce not exactly 32 bytes, invalid owner-decision outcome string, empty role, wrong nested kty in applicant acceptance, and COSE_Sign1 payload not bstr. Protocol-review support remains expanded with self-checked targets. No production claim.
- Previous Android CI on the applicant-acceptance negative self-checks completed successfully on develop/agent-ready.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Add applicant-acceptance negative self-checks for context, key ID, and curve

- Added pure-Kotlin rejection cases for applicant acceptance sketch (wrong context, empty key ID, wrong nested curve). Protocol-review support remains expanded with self-checked targets. No production claim.
- Previous Android CI on the nonce-as-tstr mutation fix completed successfully on develop/agent-ready.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Fix COSE sketch negative self-check for nonce-as-tstr mutation

- Corrected the enrollmentProofRejectsNonceAsTstr fixture mutation. The previous replace string did not match the actual hex (length mismatch), so the test received the original bstr and the assertion failed. Replaced the bstr major-type/length header (095820) with the tstr equivalent (097820) so the type mismatch is actually exercised and the self-check fails closed.
- Also restored the complete ENROLLMENT_PROOF_COSE constant that was accidentally truncated in an intermediate update.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Expand COSE sketch negative self-checks for duplicate keys, negative times, type mismatches, and COSE_Sign1 structure

- Strengthened the pure-Kotlin fixture decoder to reject duplicate map keys and added rejection cases for negative times, nonce-as-tstr, outcome-as-uint, non-empty unprotected headers, and non-bstr signatures. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change and is expected to be green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Harden COSE sketch negative self-check decoder for invalid UTF-8 and non-bstr protected headers

- Strengthened the pure-Kotlin fixture decoder so the added rejection cases for invalid UTF-8 in tstr and non-bstr protected headers now fail closed. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change and is expected to be green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Expand COSE sketch negative self-checks for type mismatches, invalid UTF-8, and COSE_Sign1 structure

- Added pure-Kotlin rejection cases for family ID as bstr, invalid UTF-8 in tstr, non-bstr protected header, five-element COSE_Sign1 array, and empty signature. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change and is expected to be green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

- Added pure-Kotlin rejection cases for COSE_Sign1 array length != 4, empty required tstr, expires-at before created-at, and wrong kty. Protocol-review support remains expanded with self-checked targets. No production claim.
- Android CI on develop/agent-ready will re-run on this change and is expected to be green.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

# FamilyMesh Project Status

Last verified: 2026-12-02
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
