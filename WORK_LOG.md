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

## 2026-12-03 — Additional COSE sketch negative self-checks (Zero-R/S, missing nonce, kid mismatch)

### Observation / Action

- Extended `CoseV2SketchNegativeSelfCheckTest` with pure-Kotlin cases that reject zero-R and zero-S signature components, enrollment-proof sketches missing the required nonce label, and kid mismatch in the protected header.
- Updated `cose-v2-negative-test-outline.md` to record the new executable coverage.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

### Impact

- Review fixtures for the draft COSE v2 profile are stronger. Still not a production parser or verifier.

### Next

- Continue protocol-review support and any remaining ADR 0009/0014 instrumentation gaps without implementing unapproved v8.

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
