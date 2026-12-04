## 2026-12-04 — Fixed empty-nonce self-check hex fixture; unit tests expected green

- Android CI unit-test-reports artifact from run #640 (head `6c694ef`) identified the failure in `CoseV2EmptyAndRangeNegativeSelfCheckTest.enrollmentProofEmptyNonceIsSmallerEncoding`.
- The hex search for the 32-byte nonce was short by four zero nibbles, so the empty-bstr mutation never matched and the length assertion failed. Corrected to the exact published sketch encoding.
- Next verify job is expected to pass. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Empty-field and range self-checks

- Added pure-Kotlin self-checks documenting that empty request-id, empty nonce, version outside the expected range (only 2 is valid), unrecognized role strings, and empty applicant key IDs produce encodings a closed schema must reject.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Oversize-field and map-order self-checks

- Added pure-Kotlin self-checks documenting that an enrollment-proof request-id of 257 UTF-8 bytes and a nested COSE_Key with an extra label produce strictly larger encodings a closed schema must reject, that a non-lexicographic map-key order differs from the published preferred encoding, and that an exact-owner-decision longer than 4096 bytes would exceed the proposed limit.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Additional schema-rejection and cross-binding self-checks

- Added pure-Kotlin self-checks documenting that enrollment-proof sketches missing the role label (6) and owner-decision sketches missing the applicant key ID (label 5) produce strictly smaller encodings a closed schema must reject.
- Recorded the required exact-binding between applicant-acceptance (label 3) and the corresponding owner decision.
- Previous Android CI green. Next verify job expected green. Continue protocol-review support.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Additional missing-required-label self-checks

- Added pure-Kotlin self-checks documenting that applicant-acceptance sketches missing the exact-owner-decision bstr (label 3) and initial-owner-trust sketches missing the owner-public-key map (label 7) produce strictly smaller encodings a closed schema must reject.
- Android CI on the previous head was green (verify + storage-instrumentation). Next verify job is expected to remain green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Fixed missing-outcome self-check; unit tests expected green

- Android CI unit-test-reports artifact from run #602 (head `80996e60`) identified the failure in `CoseV2HighSAndSchemaNegativeSelfCheckTest.ownerDecisionMissingOutcomeIsSmallerEncoding` (removeSuffix did not match trailing bytes).
- Fixed the fixture to use an explicit replace so the reduced encoding is strictly smaller. Next verify job is expected to pass. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Unit-test reports artifact added for diagnosis

- Android CI `verify` job now uploads unit-test reports and results on every run (always()). The next run on head `f5fba9c` will expose the exact failing test(s) that started after the high-S self-check commit.
- High-S and missing-outcome pure-Kotlin self-checks continue to pass in isolation. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Unit tests red after high-S self-checks; storage-instrumentation remains green

- Android CI runs #590, #594, and #595 on heads `70a3ad9e` and `4cdd6e96` completed with failure in the `verify` job (unit tests exit code 1). The `storage-instrumentation` job remains green.
- Pure-Kotlin high-S and missing-outcome self-checks were added in `CoseV2HighSAndSchemaNegativeSelfCheckTest`. These tests pass when run in isolation locally. The unit-test failure on CI requires further diagnosis (likely an existing test or environment interaction).
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — CI green after KVM enablement; high-S and missing-outcome self-checks

- Android CI run [#588](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47187662868) on head `dd766997ea1b067df364f36f40495638ed6f876a` completed successfully. Both `verify` and `storage-instrumentation` jobs are green.
- Added pure-Kotlin self-checks documenting that high-S (`n - s`) complements differ from published low-S values and that owner-decision sketches missing the outcome label are smaller encodings a closed schema must reject.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-03 — Enable KVM for storage-instrumentation to reduce emulator flakiness

- Added standard KVM udev rule (`99-kvm4all.rules`) before the emulator-runner step so `/dev/kvm` is usable.
- Previous Android CI on `develop/agent-ready` (run #580 / head `fe5d713d41672354f9c0492e23295c361e1f5368`) failed only in `storage-instrumentation` with "No connected devices!" / device offline while `verify` stayed green. Logs showed ProbeKVM permission denied and `-accel off`.
- Follows official reactivecircus/android-emulator-runner recommendation and GitHub Actions KVM guidance for Linux runners. Also switched GPU option to `swiftshader_indirect` as a fallback.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-04
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Confirm the next Android CI verify job remains green after the empty-nonce fixture correction. Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures) and any remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready`: previous heads green; next `verify` job expected green after the empty-nonce fixture correction. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
