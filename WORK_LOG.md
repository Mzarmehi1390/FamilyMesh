## 2026-12-04 — Fix empty-nonce self-check hex fixture (unit tests red)

### Observation / Action

- Downloaded unit-test-reports artifact from Android CI run #640 (head `6c694ef`) which exposed the exact failure: `CoseV2EmptyAndRangeNegativeSelfCheckTest.enrollmentProofEmptyNonceIsSmallerEncoding` asserted a smaller encoding but the replace target did not match the published 32-byte nonce (short by four zero nibbles).
- Corrected the hex search to the exact published sketch encoding so the empty-bstr mutation produces a strictly shorter encoding.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Unit-test failure diagnosed and fixed. Protocol-review fixtures remain review-only. Next Android CI verify job is expected to pass. Storage-instrumentation remains green.

### Next

- Confirm green verify job. Continue protocol-review support (additional KATs, cross-binding, schema rejections) and remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Empty-field and range self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2EmptyAndRangeNegativeSelfCheckTest` documenting that empty request-id, empty nonce, version outside the expected range, unrecognized role strings, and empty applicant key IDs produce encodings a closed schema must reject.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Confirm green verify job. Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Oversize-field and map-order self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2OversizeAndMapOrderSelfCheckTest` documenting that an enrollment-proof request-id of 257 UTF-8 bytes and a nested COSE_Key with an extra label produce strictly larger encodings a closed schema must reject, that a non-lexicographic map-key order differs from the published preferred encoding, and that an exact-owner-decision longer than 4096 bytes would exceed the proposed limit.
- Updated the negative-test outline, HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Confirm green verify job. Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Additional schema-rejection and cross-binding self-checks

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2AdditionalSchemaAndBindingSelfCheckTest` documenting that enrollment-proof sketches missing the role label and owner-decision sketches missing the applicant key ID produce strictly smaller encodings a closed schema must reject.
- Recorded the required exact-binding between applicant-acceptance (label 3) and the corresponding owner decision.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Confirm green verify job. Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Additional missing-required-label self-checks for remaining artifacts

### Observation / Action

- Added pure-Kotlin self-checks in `CoseV2MissingRequiredLabelSelfCheckTest` documenting that applicant-acceptance sketches missing the exact-owner-decision bstr (label 3) and initial-owner-trust sketches missing the owner-public-key map (label 7) produce strictly smaller encodings a closed schema must reject.
- Updated the negative-test outline to record the new executable fixtures.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Protocol-review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Continue protocol-review support (cross-binding, additional schema-rejection cases) and any remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Fix missing-outcome self-check length assertion (unit tests red)

### Observation / Action

- Downloaded unit-test-reports artifact from Android CI run #602 (head `80996e60`) which exposed the exact failure: `CoseV2HighSAndSchemaNegativeSelfCheckTest.ownerDecisionMissingOutcomeIsSmallerEncoding` asserted a smaller encoding but `removeSuffix` did not match the trailing bytes.
- Replaced the construction with an explicit `replace` of the outcome label+value (and map size a8→a7) so the reduced hex is strictly shorter, matching the closed-schema rejection intent.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Unit-test failure diagnosed and fixed. Protocol-review fixtures remain review-only. Next Android CI verify job is expected to pass.

### Next

- Confirm green verify job. Continue protocol-review support (additional KATs, cross-binding, schema rejections) and remaining ADR 0009/0014 storage instrumentation gaps without unapproved v8.

---

## 2026-12-04 — Upload unit-test reports on every verify run

### Observation / Action

- Android CI verify job was red after the high-S self-check commit while storage-instrumentation stayed green. The new pure-Kotlin tests pass in isolation; full suite failure needs the actual test report.
- Added an always() step that uploads `**/build/reports/tests/**` and `**/build/test-results/**` as the `unit-test-reports` artifact.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Next CI run will expose the exact failing unit test(s), enabling a targeted fix. Protocol-review fixtures remain review-only.

### Next

- Inspect the unit-test-reports artifact, fix the failing test, and continue protocol-review support plus ADR 0009/0014 gaps.

---

## 2026-12-04 — Unit tests red after high-S self-checks

### Observation / Action

- Android CI runs #590, #594, and #595 on heads after the high-S commit (`70a3ad9e` and later) failed in the `verify` job with unit tests exit code 1. `storage-instrumentation` remains green.
- The new pure-Kotlin high-S and missing-outcome self-checks in `CoseV2HighSAndSchemaNegativeSelfCheckTest` pass when executed in isolation. The full unit-test suite failure on CI requires further diagnosis.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF to accurately reflect the current red verify job.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Status docs now match live CI evidence. Protocol-review fixtures remain review-only.

### Next

- Diagnose the unit-test failure (likely existing test or environment interaction with the new fixtures). Continue protocol-review support and ADR 0009/0014 gaps without unapproved v8.

---

## 2026-12-04 — CI green after KVM; high-S and missing-outcome self-checks

### Observation / Action

- Android CI run #588 on head `dd766997ea1b067df364f36f40495638ed6f876a` completed successfully. Both `verify` and `storage-instrumentation` jobs are green after the KVM udev rule.
- Added pure-Kotlin self-checks in `CoseV2HighSAndSchemaNegativeSelfCheckTest` documenting high-S (`n - s`) complements from the low-S review notes and that owner-decision sketches missing the outcome label produce smaller encodings a closed schema must reject.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF to match live CI evidence and the new fixtures.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- CI was fully green at that point. Review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Continue protocol-review support and any remaining ADR 0009/0014 instrumentation gaps without implementing unapproved v8.

---

## 2026-12-03 — Enable KVM for storage-instrumentation emulator reliability

### Observation / Action

- Android CI run on prior head failed only in `storage-instrumentation` with "No connected devices!" / adb device offline while `verify` stayed green.
- Logs showed ProbeKVM permission denied (`/dev/kvm`) and emulator launched with `-accel off` (software rendering).
- Added standard KVM udev rule before the emulator-runner step so the runner user can use hardware acceleration. Switched GPU option to `swiftshader_indirect` as fallback.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Emulator boots in CI should be more reliable and faster. Protocol-review and storage test coverage continue without production claims.

### Next

- Confirm the next Android CI storage-instrumentation job is green. Continue protocol-review support and ADR 0009/0014 gaps.

---

# FamilyMesh Work Log

## 2026-12-03 — Android CI fully green after unit-test hex-pattern fix

### Observation / Action

- Hex search pattern in `CoseV2SketchNegativeSelfCheckTest.applicantAcceptanceRejectsEmptyKeyId` corrected so the empty key-id mutation matches the fixture.
- Android CI runs [#47145516616](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47145516616) (push) and [#47145540152](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47145540152) (PR) on commit `708863167e28d665ac20245ef48ea3f6c1b39a7c` both completed successfully.
- Both `verify` (unit tests + APK + schema) and `storage-instrumentation` (API 31) jobs are green.
- Updated HANDOVER, PROJECT_STATUS, and docs/HANDOFF to match live CI evidence.
- No runtime, schema, protocol, or authorization change. Room remains v7.

### Impact

- Status docs now accurately reflect green CI.
- Protocol-review support fixtures remain review-only. ADR 0006/0008/0012 gates unchanged. Authorization remains fail-closed.

### Next

- Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases).
- Advance remaining storage instrumentation gaps (ADR 0009/0014) without unapproved v8.
- Keep v8 implementation blocked pending ADR gates.

---

(Previous entries from earlier commits preserved in repository history.)
