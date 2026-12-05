## 2026-12-05 — Algorithm, signature, and encoding self-checks added

- Added pure-Kotlin self-checks in `CoseV2AlgorithmSignatureAndEncodingSelfCheckTest` documenting that closed schemas must reject wrong COSE algorithms (non-ESP256), empty/missing signatures, negative protocol versions, nonces encoded as integers, overlong created-at encodings, and empty nested COSE_Key maps.
- Previous duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Duplicate-label and missing-time self-checks added

- Added pure-Kotlin self-checks in `CoseV2DuplicateLabelAndMissingTimeSelfCheckTest` documenting that duplicate map labels produce non-canonical encodings a closed schema must reject, that enrollment-proof sketches missing the created-at-ms label produce smaller encodings, and that non-positive timestamps differ from preferred positive encodings.
- Previous nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Nested-key curve/kty and range self-checks added

- Added pure-Kotlin self-checks in `CoseV2NestedKeyAndRangeSelfCheckTest` documenting that nested COSE_Key must use kty=EC2 and crv=P-256, that empty roles produce smaller encodings a closed schema must reject, that protocol version must be in the allowed range, and that missing nested kty produces a smaller map.
- Previous empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Empty-field and nested-structure self-checks added

- Added pure-Kotlin self-checks in `CoseV2EmptyFieldAndNestedStructureSelfCheckTest` documenting that empty request-id and family-id produce smaller encodings a closed schema must reject, that nested COSE_Key maps must use definite preferred encoding (not indefinite), that missing nested coordinates produce smaller encodings, and that request-id must match across enrollment-proof and owner-decision under the proposed binding rules.
- Previous artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, empty-field, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Artifact-type, coordinate, and encoding self-checks added

- Added pure-Kotlin self-checks in `CoseV2ArtifactTypeAndCoordinateSelfCheckTest` documenting that enrollment-proof artifact-type must match the expected context, that nested COSE_Key coordinates must be exactly 32-byte bstrs, that empty outcomes and roles outside the allowed set must be rejected, and that overlong length encodings differ from preferred CBOR.
- Previous length/type/high-S, cross-binding, type-mismatch, empty-field, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Length, type, and remaining high-S self-checks added

- Added pure-Kotlin self-checks in `CoseV2LengthTypeAndHighSSelfCheckTest` documenting that high-S complements for KAT 0003 and 0004 differ from published low-S values, that nonce and key-id must be exactly 32 bytes, that role must be tstr (not integer), that outcome must be tstr (not bstr), that protocol version must use preferred short encoding, and that extra top-level labels produce larger encodings a closed schema must reject.
- Previous cross-binding, type-mismatch, empty-field, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-04 — Cross-binding and additional type-mismatch self-checks added

- Added pure-Kotlin self-checks in `CoseV2CrossBindingAndTypeSelfCheckTest` documenting that applicant key-id must be bstr (not tstr), outcome must be tstr (not integer), empty outcome must be rejected, version must be integer (not tstr), and that family-id must exactly match across enrollment-proof and owner-decision under the proposed binding rules.
- Previous type-mismatch and empty-field fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

# FamilyMesh Handover

Last synchronized: 2026-12-05
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`
Preferred agent branch: `develop/agent-ready`

## Next exact engineering action

Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches) and any remaining storage instrumentation gaps (ADR 0009/0014) without claiming production COSE/E2EE/P2P. Keep Room v8 implementation blocked pending ADR gates (0006, 0008, 0012). Authorization remains fail-closed. Do not silently replace lost device keys.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`, `core:designsystem`, `core:identity`.
- No central messaging backend. Never claim E2EE messaging, P2P, BLE, Wi-Fi Direct, relay, production authorization, revocation, or recovery exist.
- Authorization remains fail-closed until a reviewed trusted membership resolver exists.
- Do NOT implement Room v8 owner-ledger / FMJA1 digest or change expiry behavior until ADR gates are explicitly satisfied.
- Do not silently replace lost device keys.
- Room remains at schema version 7.

## Current CI expectation

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after algorithm/signature/encoding fixtures expected green. Prior runs on duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, and length/type/high-S fixtures confirmed green. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
