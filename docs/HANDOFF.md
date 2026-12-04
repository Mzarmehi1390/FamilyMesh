## 2026-12-04 — Fixed empty-nonce self-check hex fixture; unit tests expected green

- CI unit-test-reports artifact (run #640 on head `6c694ef`) identified the failure in `CoseV2EmptyAndRangeNegativeSelfCheckTest.enrollmentProofEmptyNonceIsSmallerEncoding`.
- The replace target for the 32-byte nonce was short by four zero nibbles, so the empty-bstr mutation never matched. Corrected to the exact published sketch encoding.
- Next verify job expected to pass. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Empty-field and range self-checks

- Added pure-Kotlin fixtures for empty request-id, empty nonce, version outside expected range, invalid role, and empty applicant key ID.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Oversize-field and map-order self-checks

- Added pure-Kotlin fixtures for request-id of 257 bytes, nested COSE_Key extra label, non-lexicographic map-key order, and exact-owner-decision oversize.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Additional schema-rejection and cross-binding self-checks

- Added pure-Kotlin fixtures for enrollment-proof missing role and owner-decision missing applicant key ID.
- Recorded required exact-binding between applicant-acceptance and owner decision.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Additional missing-required-label self-checks

- Added pure-Kotlin fixtures for applicant-acceptance missing exact-owner-decision and initial-owner-trust missing owner-public-key.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Fixed missing-outcome self-check; unit tests expected green

- CI unit-test-reports artifact (run #602) identified the failure in `CoseV2HighSAndSchemaNegativeSelfCheckTest.ownerDecisionMissingOutcomeIsSmallerEncoding`.
- Fixed fixture construction so the reduced encoding is strictly smaller. Next verify job expected to pass.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Unit-test reports now uploaded on every verify run

- Added always() artifact upload for unit-test reports and results so the current red verify job (and future failures) expose exact failing tests.
- High-S pure-Kotlin self-checks still pass in isolation. Diagnosis of the full suite failure continues.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Unit tests red; storage-instrumentation green after high-S checks

- Android CI on latest `develop/agent-ready` heads has a red `verify` job (unit tests). `storage-instrumentation` remains green.
- High-S and missing-outcome pure-Kotlin self-checks added; they pass locally in isolation. Unit-test failure needs diagnosis.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — CI green after KVM; additional high-S/schema self-checks

- Android CI run #588 on `dd766997ea1b067df364f36f40495638ed6f876a` completed successfully: both `verify` and `storage-instrumentation` green.
- Added pure-Kotlin high-S complement and missing-outcome self-checks for protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-03 — Enable KVM for storage-instrumentation emulator

- Added KVM udev rule so hardware acceleration is available. Addresses prior "No connected devices" / device-offline failures in the API 31 instrumentation job.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh — AI / automation handoff

**Repository:** https://github.com/Mzarmehi1390/FamilyMesh  
**Default branch:** `main`  
**Preferred agent branch:** `develop/agent-ready`

This file is the short entry point. Detailed history lives in the longer docs.

| Doc | Use |
| --- | --- |
| [HANDOVER.md](../HANDOVER.md) | Authoritative next actions, blockers, CI notes |
| [PROJECT_STATUS.md](../PROJECT_STATUS.md) | Capability matrix and verification evidence |
| [WORK_LOG.md](../WORK_LOG.md) | Chronological engineering log |
| [docs/roadmap.md](./roadmap.md) | Milestone checklist |
| [docs/AGENTS.md](./AGENTS.md) | Rules for coding agents |

## Next exact engineering action

Confirm the next Android CI verify job remains green after the empty-nonce fixture correction. Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures) and remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Hard invariants (never violate)

- Native Android only (Kotlin, Compose, existing modules). No central messaging backend.
- NEVER claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
