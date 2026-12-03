## 2026-12-03 — Enable KVM for storage-instrumentation to reduce emulator flakiness

- Added standard KVM udev rule (`99-kvm4all.rules`) before the emulator-runner step so `/dev/kvm` is usable.
- Previous Android CI on `develop/agent-ready` (run #580 / head `fe5d713d41672354f9c0492e23295c361e1f5368`) failed only in `storage-instrumentation` with "No connected devices!" / device offline while `verify` stayed green. Logs showed ProbeKVM permission denied and `-accel off`.
- Follows official reactivecircus/android-emulator-runner recommendation and GitHub Actions KVM guidance for Linux runners. Also switched GPU option to `swiftshader_indirect` as a fallback.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-03 — Additional COSE sketch negative self-checks

- Added pure-Kotlin unit tests covering Zero-R / Zero-S signature components, missing required nonce on enrollment-proof sketches, and kid mismatch in protected headers.
- Updated negative-test outline and WORK_LOG.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-03
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Confirm the KVM-enabled storage-instrumentation job returns green on the next Android CI run. Continue protocol-review support (additional KATs, cross-binding, schema-rejection cases) and any remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready`: `verify` remains green. `storage-instrumentation` was red on the prior head due to emulator flakiness (no devices / offline); KVM enablement has been added and the next run is expected to be more reliable. No production COSE, E2EE, or network transport is claimed.
