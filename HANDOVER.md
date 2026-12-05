## 2026-12-05 — Nonce cross-binding and key-id mismatch self-checks

- Added pure-Kotlin self-checks in `CoseV2NonceCrossBindingAndKeyIdMismatchSelfCheckTest` documenting that closed schemas must reject nonce values that do not match across nested enrollment artifacts and key identifiers that do not correspond to the signed public key.
- Previous algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Algorithm-mismatch fixture encoding fix

- Corrected `CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest` so wrong-alg and missing-alg cases replace the actual published protected-header prefix `a30128` (alg = -9 / ESP256) instead of a non-existent `0126`. Assertions now document real encoding differences.
- Previous algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Algorithm-mismatch and request-id cross-binding self-checks

- Added pure-Kotlin self-checks in `CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest` documenting that closed schemas must reject protected headers with the wrong COSE algorithm (not ESP256/-9) and request-id values that do not match across nested enrollment artifacts.
- Previous family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Family-id cross-binding and applicant-key-id self-checks

- Added pure-Kotlin self-checks in `CoseV2FamilyIdCrossBindingAndApplicantKeyIdSelfCheckTest` documenting that closed schemas must reject family-id mismatches across nested artifacts and applicant key IDs that are not exactly 32 bytes.
- Previous signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Signature-as-array and protected-as-map self-checks

- Added pure-Kotlin self-checks in `CoseV2SignatureAsArrayAndProtectedAsMapSelfCheckTest` documenting that closed schemas must reject signatures encoded as arrays (instead of bstr), protected headers encoded as maps (instead of bstr), COSE_Sign1 arrays missing the signature element, and nested public keys with wrong kty.
- Previous outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after nonce cross-binding/key-id mismatch fixtures expected green. Prior runs on algorithm-mismatch encoding fix, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding (after fix), duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, and length/type/high-S fixtures confirmed green. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
