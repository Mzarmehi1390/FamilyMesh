## 2026-12-05 — Outcome-mutation and nested-type self-checks

- Added pure-Kotlin self-checks in `CoseV2OutcomeMutationAndNestedTypeSelfCheckTest` documenting that closed schemas must reject owner-decision outcome mutations (APPROVED vs REJECTED), nested public keys encoded as bstr instead of maps, non-integer timestamps, and exact-owner-decision values that are not valid COSE_Sign1 objects.
- Previous unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Unprotected-header and content-type self-checks

- Added pure-Kotlin self-checks in `CoseV2UnprotectedHeaderAndContentTypeSelfCheckTest` documenting that closed schemas must reject non-empty unprotected headers, missing or mismatched content-type values, and unprotected headers that are not maps.
- Previous indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Indefinite-length and signature-type self-checks

- Added pure-Kotlin self-checks in `CoseV2IndefiniteLengthAndSignatureTypeSelfCheckTest` documenting that closed schemas must reject indefinite-length maps, signatures encoded as integers, protected headers that are not byte strings, and COSE_Sign1 arrays with extra elements.
- Previous long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Long-signature, wrong-tag, and payload-type self-checks

- Added pure-Kotlin self-checks in `CoseV2LongSignatureWrongTagAndPayloadTypeSelfCheckTest` documenting that closed schemas must reject signatures longer than 64 bytes, COSE objects that do not use tag 18, payloads that are not maps, zero timestamps, and trailing bytes after a complete COSE_Sign1.
- Previous algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-05 — Algorithm/nonce self-check alignment and missing-alg/short-signature fixtures

- Aligned `CoseV2AlgorithmSignatureAndEncodingSelfCheckTest` replace targets with the actual checked-in sketch encodings (a30128 protected header, longer nonce bstr) so the pure-Kotlin fixtures correctly document rejection of non-ESP256 algorithms and non-bstr nonces.
- Added `CoseV2MissingAlgAndShortSignatureSelfCheckTest` documenting that closed schemas must reject protected headers missing the alg label and signatures shorter than 64 bytes.
- Previous algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after outcome-mutation/nested-type fixtures expected green. Prior runs on unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding (after fix), duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, and length/type/high-S fixtures confirmed green. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
