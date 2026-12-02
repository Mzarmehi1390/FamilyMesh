## 2026-12-02 — Add more COSE sketch negative self-checks for version type, key-ID length, unprotected header type, and outcome length

- Added pure-Kotlin rejection cases for protocol version as tstr, key ID wrong length, COSE_Sign1 unprotected header not map, and invalid outcome. Strengthens review fixtures.
- Previous Android CI on the PENDING-outcome length fix is expected green on develop/agent-ready.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Add more COSE sketch negative self-checks for version, nonce length, outcome, role, nested kty, and payload type

- Added pure-Kotlin rejection cases for wrong protocol version, nonce not exactly 32 bytes, invalid owner-decision outcome string, empty role, wrong nested kty in applicant acceptance, and COSE_Sign1 payload not bstr. Strengthens review fixtures.
- Previous Android CI on the applicant-acceptance negative self-checks completed successfully on develop/agent-ready.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Add applicant-acceptance negative self-checks for context, key ID, and curve

- Added pure-Kotlin rejection cases for applicant acceptance sketch (wrong context, empty key ID, wrong nested curve). Strengthens review fixtures.
- Previous Android CI on the nonce-as-tstr mutation fix completed successfully on develop/agent-ready.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Fix COSE sketch negative self-check for nonce-as-tstr mutation

- Corrected the enrollmentProofRejectsNonceAsTstr fixture mutation. The previous replace string did not match the actual hex (length mismatch), so the test received the original bstr and the assertion failed. Replaced the bstr major-type/length header (095820) with the tstr equivalent (097820) so the type mismatch is actually exercised and the self-check fails closed.
- Also restored the complete ENROLLMENT_PROOF_COSE constant that was accidentally truncated in an intermediate update.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

## 2026-12-02 — Expand COSE sketch negative self-checks for duplicate keys, negative times, type mismatches, and COSE_Sign1 structure

- Strengthened the pure-Kotlin fixture decoder to reject duplicate map keys. Added rejection cases for negative created-at-ms, nonce as tstr, outcome as uint, non-empty unprotected header, and non-bstr signature. Strengthens review fixtures.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Harden COSE sketch negative self-check decoder for invalid UTF-8 and non-bstr protected headers

- Strengthened the pure-Kotlin fixture decoder to reject malformed UTF-8 in tstr values and to require that the COSE_Sign1 protected header is a bstr. The previously added rejection cases now fail closed as intended.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Expand COSE sketch negative self-checks for type mismatches, invalid UTF-8, and COSE_Sign1 structure

- Added pure-Kotlin rejection cases for family ID as bstr, invalid UTF-8 in tstr, non-bstr protected header, five-element COSE_Sign1 array, and empty signature. Strengthens review fixtures.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-02 — Expand COSE sketch negative self-checks for array length, empty fields, time order, and wrong kty

- Added pure-Kotlin rejection cases for COSE_Sign1 array length != 4, empty required tstr fields, expires-at before created-at, and wrong kty in nested COSE_Key. Strengthens review fixtures.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

# Agent guide (AI and automation)

Concise rules for automated coding agents working on FamilyMesh.

## Mission

Private, decentralized, **end-to-end encrypted by design** family messaging on **native Android**. Advance Milestone 1 (identity & trusted enrollment) carefully. Do not invent production security claims.

## Read first every session

1. [HANDOVER.md](../HANDOVER.md) — current package, blockers, next exact action
2. [PROJECT_STATUS.md](../PROJECT_STATUS.md) — what is implemented vs blocked
3. [docs/roadmap.md](./roadmap.md) — milestone checklist
4. Relevant ADRs under `docs/architecture/decisions/` before schema/protocol changes

## Hard invariants

- **Native Android only:** Kotlin, Jetpack Compose, Gradle Kotlin DSL, modules `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- **No centralized messaging backend** as a substitute for the product model.
- **Never claim** E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production membership authorization, revocation, or recovery exist until implemented and reviewed.
- **Authorization stays fail-closed** (`DenyAllFamilyMembershipResolver` default) until a reviewed trusted membership resolver exists.
- **Do not silently replace** a lost/invalidated device key.
- Enrollment today is **local / manual text transfer** — not a network protocol.

## Allowed high-value work

- Unit tests, Room DAO / instrumentation tests, migration fixtures (per ADR 0009/0014)
- CI reliability (emulator boot, Gradle Wrapper when ready)
- Documentation accuracy (HANDOVER, PROJECT_STATUS, WORK_LOG, ADRs)
- Security hardening of existing enrollment codecs/verifiers
- Additive, reviewed schema work **only after** documented ADR gates (e.g. 0006, 0008, 0012)

## Disallowed without explicit human approval

- Implementing network transport, BLE, Wi-Fi Direct, or relays
- Claiming COSE v2 / production wire format is “done” without vectors + review
- Weakening fail-closed authorization
- Breaking Room migration chain or deleting enrollment request facts required for FMJA1
- Shipping secrets, debug backdoors, or cleartext traffic enables

## Quality bar

- Prefer evidence from CI (unit + instrumentation) over narrative claims
- Update `WORK_LOG.md` and refresh `HANDOVER.md` / `PROJECT_STATUS.md` when you change status
- Keep commits focused; message should state security/test impact
- Schema changes: additive migrations only; coordinate owner ledger + replay digest per ADR 0012

## Build / CI notes

- `main` / this branch still lack the Gradle Wrapper. PR #2 carries the pinned Gradle 8.13 wrapper candidate and remains Draft/unmerged; its latest head `f47634412bf0f2c9b967a1f55fe6cdf567b79244` has green Android CI ([#45943777424](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/45943777424)).
- `android-ci.yml`: unit tests, assembleDebug, APK artifact; storage instrumentation on emulator (now with resource limits, `-gpu off`, and a three-attempt recovery script for flaky system crashes).
- Do not treat a green `verify` job alone as full security or migration proof

## Throughput for hourly automations

Maximize useful work per run: fix CI, close test gaps, advance the **current** work package from HANDOVER, update status docs. Stop only when blocked on product/security decisions listed in ADRs (e.g. expiry policy ADR 0006) or on human review gates.
