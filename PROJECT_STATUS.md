## 2026-11-30 — Harden emulator instrumentation against system crashes

- Raised API 31 AVD memory to 3072 MiB and expanded the single-command retry to three attempts with adb restart between tries after a system-crash abort on develop/agent-ready.
- Bumped checkout and setup-java to v5; cache key to v3.
- No runtime, schema, or authorization change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-11-30 — Exact complete tagged COSE_Sign1 for complete-payload sketches

- Published exact complete tagged COSE_Sign1 (tag 18) byte strings for the four complete payload sketches.
- Protocol-review support expanded without claiming production approval.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-11-30 — Exact low-S R||S signatures for complete-payload digests

- Published exact low-S R||S (64-byte) signatures over the four Sig_structure digests.
- Protocol-review support expanded without claiming production approval.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-11-30 — Exact SHA-256 digests for complete-payload Sig_structures

- Published exact SHA-256 digests of the four deterministic Sig_structure CBOR encodings.
- Protocol-review support expanded without claiming production approval.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

## 2026-11-30 — Exact Sig_structure CBOR encodings for complete-payload sketches

- Published exact deterministic Sig_structure CBOR encodings for the four complete payload sketches.
- Protocol-review support expanded without claiming production approval.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft with green CI on its head.
- Room remains v7. Do not implement the proposed v8 owner-decision ledger/FMJA1 digest or alter expiry semantics until the ADR 0006/0008/0012 gates are explicitly approved. Keep membership authorization fail-closed and never replace a lost device key.

# FamilyMesh Project Status

Last verified: 2026-11-30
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

## Work package classification

| Area | Status | Evidence / limitation |
|---|---|---|
| Native Android + Compose foundation | IMPLEMENTED_AND_TESTED | CI builds debug APK |
| Modular Gradle architecture | IMPLEMENTED_AND_TESTED | Five modules present |
| Room / DataStore local storage | IMPLEMENTED_AND_INSTRUMENTED | Room schema v7; historical fixtures v1–v7 checked in; MigrationTestHelper coverage present and CASCADE assertions now correct; emulator job hardened (memory 3072 MiB + 3-attempt adb-restart retry); concurrent same-artifact receipt-time race, opposite-outcome/finalization races, nonce consumption races, applicant/owner database isolation, identical concurrent decision import, and file-backed reopen durability for decisions and finalizations now instrumented (current behavior: one success + CONFLICT or ALREADY_RECORDED or failure; isolation and durability hold) |
| Android Keystore device signing | IMPLEMENTED_AND_INSTRUMENTED | P-256-only verification enforced; API 31 and API 34 instrumentation green on PR #2 |
| Signed enrollment proof | IMPLEMENTED_AND_TESTED | Bounded local codec and verifier tests; CanonicalBase64Url residual-length, partial-padding, and round-trip coverage expanded; P-256 parser now rejects non-exact re-encodings (trailing bytes, non-canonical DER) in addition to prior negative cases |
| Local nonce replay protection | IMPLEMENTED_AND_TESTED | One database only; not distributed |
| Initial-owner trust bootstrap/pinning | IMPLEMENTED_AND_TESTED | Manual out-of-band fingerprint comparison |
| Signed owner decision | IMPLEMENTED_AND_TESTED | Service resolves the pin itself; tests reject missing, mismatched, and ambiguous pins |
| Applicant acceptance + owner finalization | IMPLEMENTED_AND_TESTED | Both signatures verified; local Room v7 record |
| Production membership authorization | BLOCKED | No trusted resolver; default denies all |
| Canonical COSE protocol | IN_PROGRESS | Draft v2 profile + four primitive KATs (all artifact contexts) + negative-test outline with concrete mutation examples for all four KATs plus complete-payload sketches + exact Sig_structure CBOR encodings (non-signature) + exact SHA-256 digests of those Sig_structures + exact low-S R||S signatures over the digests + exact complete tagged COSE_Sign1 objects + schema-derived rejection cases; not production |
| Invitations / revocation / recovery | NOT_STARTED | Requires reviewed lifecycle and authority model |
| E2EE messaging | NOT_STARTED | No message crypto implementation |
| BLE / Wi-Fi Direct / internet P2P / relay | NOT_STARTED | No transport implementation |
| Cross-device synchronization | NOT_STARTED | Manual text transfer only |
| Gradle Wrapper | IN_PROGRESS | Pinned 8.13 wrapper on PR #2 (green CI); not yet on main |
| Android instrumentation / device validation | PARTIALLY_VERIFIED | Storage job now uses higher-memory three-attempt adb-restart retry; full suite green on PR #2 candidate; new identical-decision, Base64URL, P-256 parser, and reopen durability tests pending CI confirmation on the hardened branch |

## Immediate priority

Complete the Identity & Trusted Enrollment protocol review. Keep authorization
integration and network transport blocked until canonical encoding, key IDs,
signature representation, replay scope, trust ceremony, and recovery/
revocation semantics have been reviewed.

Do not implement Room v8 until ADR 0006/0008/0012 gates are satisfied.
