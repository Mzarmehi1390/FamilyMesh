## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

- Added pure-Kotlin rejection cases for protocol version as tstr, key ID wrong length, COSE_Sign1 unprotected header not map, and invalid outcome. Strengthens review fixtures.
- Previous Android CI on the PENDING-outcome length fix is expected green on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Fix CBOR length in ownerDecisionRejectsInvalidOutcome negative self-check

- Corrected the PENDING outcome mutation hex (0x68 → 0x67) so the test exercises the closed-schema rejection instead of failing on invalid CBOR. Previous verify job failed solely on this unit test; instrumentation stayed green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Add more COSE sketch negative self-checks for version, nonce length, outcome, role, nested kty, and payload type

- Added pure-Kotlin rejection cases for wrong protocol version, nonce not exactly 32 bytes, invalid owner-decision outcome string, empty role, wrong nested kty in applicant acceptance, and COSE_Sign1 payload not bstr. Strengthens review fixtures.
- Previous Android CI on the applicant-acceptance negative self-checks completed successfully on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Add applicant-acceptance negative self-checks for context, key ID, and curve

- Added pure-Kotlin rejection cases for applicant acceptance sketch (wrong context, empty key ID, wrong nested curve). Strengthens review fixtures.
- Previous Android CI on the nonce-as-tstr mutation fix completed successfully on develop/agent-ready.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Fix COSE sketch negative self-check for nonce-as-tstr mutation

- Corrected the enrollmentProofRejectsNonceAsTstr fixture mutation. The previous replace string did not match the actual hex (length mismatch), so the test received the original bstr and the assertion failed. Replaced the bstr major-type/length header (095820) with the tstr equivalent (097820) so the type mismatch is actually exercised and the self-check fails closed.
- Also restored the complete ENROLLMENT_PROOF_COSE constant that was accidentally truncated in an intermediate update.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Expand COSE sketch negative self-checks for duplicate keys, negative times, type mismatches, and COSE_Sign1 structure

- Strengthened the pure-Kotlin fixture decoder to reject duplicate map keys. Added rejection cases for negative created-at-ms, nonce encoded as tstr, outcome encoded as uint, non-empty unprotected header, and non-bstr signature. Strengthens review fixtures.
- CI re-running on develop/agent-ready; expected green.
- PR #2 remains the integration candidate.
- Room remains v7. Keep ADR 0006/0008/0012 implementation gates closed. Authorization remains fail-closed; do not replace lost device keys.

## 2026-12-02 — Harden COSE sketch negative self-check decoder for invalid UTF-8 and non-bstr protected headers

- Strengthened the pure-Kotlin fixture decoder to reject malformed UTF-8 in tstr values and to require that the COSE_Sign1 protected header is a bstr. The previously added rejection cases now fail closed as intended.
- CI re-running on develop/agent-ready; expected green.
- PR #2 remains the integration candidate.
- Room remains v7. Keep ADR 0006/0008/0012 implementation gates closed. Authorization remains fail-closed; do not replace lost device keys.

## 2026-12-02 — Expand COSE sketch negative self-checks for type mismatches, invalid UTF-8, and COSE_Sign1 structure

- Added pure-Kotlin rejection cases for family ID as bstr, invalid UTF-8 in tstr, non-bstr protected header, five-element COSE_Sign1 array, and empty signature. Strengthens review fixtures.
- CI re-running on develop/agent-ready; expected green.
- PR #2 remains the integration candidate.
- Room remains v7. Keep ADR 0006/0008/0012 implementation gates closed. Authorization remains fail-closed; do not replace lost device keys.

## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

- Added pure-Kotlin rejection cases for COSE_Sign1 array length != 4, empty required tstr fields, expires-at before created-at, and wrong kty in nested COSE_Key. Strengthens review fixtures.
- CI re-running on develop/agent-ready; expected green.
- PR #2 remains the integration candidate.
- Room remains v7. Keep ADR 0006/0008/0012 implementation gates closed. Authorization remains fail-closed; do not replace lost device keys.

# FamilyMesh — AI / automation handoff

**Repository:** https://github.com/Mzarmehi1390/FamilyMesh  
**Default branch:** `main`  
**Agent-oriented docs branch (if unmerged):** `develop/agent-ready`

This file is the short entry point. Detailed history lives in the longer docs.

| Doc | Use |
| --- | --- |
| [HANDOVER.md](../HANDOVER.md) | Authoritative next actions, blockers, CI notes |
| [PROJECT_STATUS.md](../PROJECT_STATUS.md) | Capability matrix and verification evidence |
| [WORK_LOG.md](../WORK_LOG.md) | Chronological engineering log |
| [docs/roadmap.md](./roadmap.md) | Milestone checklist |
| [docs/AGENTS.md](./AGENTS.md) | Rules for AI agents |
| [docs/architecture/overview.md](./architecture/overview.md) | Architecture |
| ADRs in `docs/architecture/decisions/` | Design gates before implementation |

## Product in one paragraph

FamilyMesh is a **native Android** app for private family messaging. Milestone 0 foundation is in place. Milestone 1 has a **local, manually transferred** enrollment prototype (signed request → owner decision → applicant acceptance → owner finalization into Room). It is **not** production messaging: no E2EE messages, no P2P/network, no production authorization resolver.

## Current engineering focus (do this next)

From HANDOVER (verify against latest `main` each run):

1. Prefer **green CI** and expanding Room migration / instrumentation coverage (historical fixtures v1–v7 checked in; foreign-key PRAGMA now enabled in migration tests; emulator job hardened against flaky system crashes with a three-attempt recovery script; concurrent same-artifact receipt-time, opposite-outcome/finalization, nonce consumption, applicant/owner database isolation, identical concurrent decision import, P-256 parser negative cases, and file-backed reopen durability for decisions and finalizations now covered). The P-256 parser now also rejects non-exact re-encodings (trailing bytes, flipped internal byte, leading/inserted zero).
2. **Do not** implement Room v8 owner-ledger / FMJA1 digest until ADR gates (0006 expiry policy, 0008/0012 design approval) are satisfied — document and test toward those gates if blocked.
3. Protocol review remains open (COSE v2 draft ADR 0003; custom v1 envelopes still ship). Four primitive KATs now cover all artifact contexts (0001–0004), negative-test outline includes concrete mutation examples for all four KATs plus complete-payload sketches, exact Sig_structure CBOR encodings (non-signature), exact SHA-256 digests of those Sig_structures, exact low-S R||S signatures over the digests, exact complete tagged COSE_Sign1 objects, and unit-test self-checks for the sketches/digests/tagged objects (negative COSE_Key labels now correctly handled, overlong integer encodings now rejected, preferred shortest encodings restored for sketches, additional negative cases for trailing/mutations/indefinite-length/unsupported major types, schema rejections for extra labels/type mismatches/time constraints/wrong curve/wrong kty/empty fields/array length/invalid UTF-8/non-bstr protected headers/empty signatures/duplicate keys/negative times/nonce-as-tstr/outcome-as-uint/non-empty unprotected headers/non-bstr signatures/applicant-acceptance context/key-ID/curve/wrong version/nonce length/invalid outcome/empty role/nested kty/payload not bstr/version-as-tstr/key-ID length/unprotected-header type, and structural rejections for map-in-array / wrong tag); a review-only payload schema proposal (with size analysis) is available, low-S/signature-conversion review notes have been added, and complete-payload vector guidance is present. Full schemas remain open.
4. PR #2 contains a pinned Gradle 8.13 Wrapper candidate and remains Draft/unmerged, so `main` still does not include it. Its current head has full green CI.

## What NOT to do

- Replace decentralized design with a central chat server
- Claim security properties that are not implemented
- Open authorization to “allow all” for convenience
- Large speculative refactors unrelated to the current work package

## For hourly automation runs

1. Read HANDOVER + PROJECT_STATUS + roadmap + AGENTS
2. Check latest Actions on `main` / this branch
3. Execute as many unblocked checklist items as possible in one sprint
4. Commit via GitHub tools; refresh HANDOVER/PROJECT_STATUS/WORK_LOG when status changes
5. Reply to the owner in **Persian** with commits, CI links, and remaining blockers
