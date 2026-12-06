## 2026-12-06 — Overlong-integer and content-type mismatch self-checks

- Added pure-Kotlin self-checks in `CoseV2OverlongIntegerAndContentTypeSelfCheckTest` documenting that closed schemas must reject overlong CBOR integer encodings for protocol version and timestamps, payloads that are text strings instead of maps, content-types that do not match the enrollment artifact context, and untagged COSE_Sign1 arrays.
- Previous indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Indefinite-string and simple-value self-checks

- Added pure-Kotlin self-checks in `CoseV2IndefiniteStringAndSimpleValueSelfCheckTest` documenting that closed schemas must reject indefinite-length text/byte strings and simple values (true/null) where preferred definite CBOR encodings are required.
- Previous signature-length/timestamp-order, nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

## 2026-12-06 — Signature length and timestamp order self-checks

- Added pure-Kotlin self-checks in `CoseV2SignatureLengthAndTimestampOrderSelfCheckTest` documenting that closed schemas must reject COSE signatures that are not exactly 64 bytes and timestamps that are non-positive or that violate simple ordering constraints.
- Previous nonce cross-binding/key-id mismatch, algorithm-mismatch/request-id, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, type-mismatch, and oversize fixtures remain. Storage-instrumentation remains green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.

(Previous entries preserved.)

# FamilyMesh Handover

Last synchronized: 2026-12-06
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

Android CI (`android-ci.yml`) on `develop/agent-ready`: head after overlong-integer/content-type fixtures expected green. Prior runs on indefinite-string/simple-value, signature-length/timestamp-order, nonce cross-binding/key-id mismatch, algorithm-mismatch encoding fix, family-id cross-binding/applicant-key-id, signature-as-array/protected-as-map, outcome-mutation/nested-type, unprotected-header/content-type, indefinite-length/signature-type, long-signature/wrong-tag/payload-type, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding (after fix), duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, and length/type/high-S fixtures confirmed green. `storage-instrumentation` remains green. Unit-test reports continue to be uploaded. KVM enablement resolved prior emulator flakiness. No production COSE, E2EE, or network transport is claimed.
