## 2026-12-01 — Support COSE negative integer keys in payload sketch self-check

- Extended the pure-Kotlin CBOR decoder in `CoseV2PayloadSketchSelfCheckTest` to handle major type 1 (negative integers). The published sketches embed standard COSE_Key maps with keys -1/-2/-3; the previous decoder rejected them, causing unit-test failures on develop/agent-ready.
- Assertions now expect the correct negative keys. Sketch documentation annotations clarified.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI expected to go green after this lands on develop/agent-ready.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Fix COSE payload sketch self-check compilation

- Fixed unresolved `shr`/`and` on `Byte` in `CoseV2PayloadSketchSelfCheckTest` by converting CBOR major/info extraction to unsigned Int arithmetic. The pure-Kotlin decoder now compiles under the project's Kotlin version without experimental imports.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run on this change (previous head failed unit-test compile).
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Self-checks for COSE v2 complete-payload sketches, digests, and tagged objects

- Added pure-Kotlin unit tests (`CoseV2PayloadSketchSelfCheckTest`, `CoseV2VectorDigestSelfCheckTest`, `CoseV2CompleteCoseSign1SelfCheckTest`) that hard-code the published review-only complete-payload CBOR sketches, Sig_structure encodings, SHA-256 digests, and complete tagged COSE_Sign1 objects. The tests confirm structure, digests, tag 18, and embedded signatures for independent second-implementation targets.
- Expanded `P256PublicKeyParserTest` with additional negative cases for non-exact encodings (flipped internal byte, leading zero, inserted zero).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-11-30 — Harden emulator instrumentation retries against system crashes

- Increased storage-instrumentation retry attempts from 2 to 3 and added explicit emulator/adb recovery (`adb emu kill`, `adb kill-server`, restart) between attempts after transient system crashes aborted the suite.
- Timeout raised slightly to accommodate the extra attempt. No test logic, Room schema, or runtime change.
- Latest Android CI on develop/agent-ready will re-run on this change.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-01
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Land the negative-integer decoder support so Android CI unit tests are green on develop/agent-ready. Continue protocol-review support (independent second-implementation verification against the now self-checked complete tagged COSE_Sign1 targets, further cross-binding cases, or full schema freezes) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
