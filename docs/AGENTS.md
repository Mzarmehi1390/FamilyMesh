## 2026-12-06 — Missing-y-coordinate, wrong-kty, and short-signature self-checks

- Added pure-Kotlin fixtures in `CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest` for missing y-coordinate, key-type as text, short signature, algorithm as positive integer, and payload as integer.
- Previous wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Wrong-curve, large-timestamp, and mutated-content-type self-checks

- Added pure-Kotlin fixtures in `CoseV2WrongCurveLargeTimestampAndMutatedContentTypeSelfCheckTest` for wrong curve, oversized timestamps, missing x-coordinate, mutated content-type, and non-empty unprotected header.
- Previous content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Content-type as bstr and empty payload self-checks

- Added pure-Kotlin fixtures in `CoseV2ContentTypeAsBstrAndEmptyPayloadSelfCheckTest` for content-type encoded as bstr and empty COSE_Sign1 payloads.
- Previous empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, and earlier fixtures remain. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-01 — Enforce preferred CBOR integer encoding in COSE sketch self-checks

- Added overlong-encoding rejection to the pure-Kotlin CBOR readers used by the sketch self-checks. Strengthens review fixtures.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-01 — Negative self-checks for COSE sketches and tagged objects

- Added pure-Kotlin unit tests that reject trailing bytes, overlong encodings, and simple mutations on the published complete-payload sketches and tagged COSE_Sign1 objects. Strengthens review fixtures.
- Complete primitive KAT set (0001–0004) and mutation coverage remain checked in.
- Integration candidate PR #2 remains Draft at head with its own green CI.
- Historical Room fixtures and migration CASCADE coverage are validated on this branch.
- Keep PR #2 Draft pending protocol/security/owner reviews. Do not implement Room v8, owner-ledger/FMJA1 digest, or expiry-policy changes before ADR 0006/0008/0012 approval. Membership authorization remains fail-closed; lost device keys must not be replaced.

## 2026-12-01 — Fix COSE payload sketch self-check for negative COSE_Key labels

- Decoder now supports major type 1 so nested COSE_Key maps with standard negative labels parse and the previously failing unit tests pass.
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
