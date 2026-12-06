# FamilyMesh Project Status

Last updated: 2026-12-07

## Capability matrix (high-level)

| Area | Status | Notes |
| --- | --- | --- |
| Android foundation (API 31+, Compose, modular, DI, DataStore, Room) | Implemented | Room schema v7 only |
| Local device identity (Keystore P-256) | Implemented | Instrumentation on API 31/34 present |
| Local enrollment proof / decision / acceptance / finalization | Implemented (local only) | Fail-closed authorization; no production membership grant |
| COSE v2 review fixtures / KATs / negative self-checks | Review-only support | Pure-Kotlin self-checks including Zero-R/S, missing nonce, kid mismatch, high-S complements (0001–0004), missing outcome, missing exact-decision, missing public-key, missing role, missing applicant key ID, exact-binding note, oversize request-id (257 bytes), nested extra label, non-lexicographic map order, exact-owner-decision oversize, empty request-id, empty nonce, empty family-id, version out of range, invalid role, empty applicant key ID, public-key-as-bstr, created-at-as-float, key-id-as-tstr, outcome-as-integer, empty outcome, version-as-tstr, family-id cross-binding, exact 32-byte nonce/key-id length, role-as-integer, outcome-as-bstr, overlong version, extra top-level label, mismatched artifact-type, nested coordinate wrong length/type, invalid role string, overlong length encoding, empty request-id/family-id, indefinite nested COSE_Key, missing nested y-coordinate, request-id cross-binding, empty exact-owner-decision, nested wrong kty/crv, empty role, protocol version zero/high, missing nested kty, duplicate map labels, missing created-at-ms, non-positive timestamps, wrong COSE algorithm, empty signature, negative protocol version, nonce-as-integer, overlong created-at, empty nested key map, missing alg label, short signature, long signature, wrong COSE tag, payload-as-array, zero timestamp, trailing bytes, indefinite-length map, signature-as-integer, non-bstr protected header, extra COSE_Sign1 array element, non-empty unprotected header, missing/wrong content-type, unprotected-as-array, outcome mutation (APPROVED vs REJECTED), nested public-key-as-bstr, non-integer timestamp, invalid nested decision, signature-as-array, protected-as-map, short COSE_Sign1 array, wrong nested kty, family-id cross-binding, applicant key ID wrong length, algorithm mismatch (wrong alg), request-id cross-binding, nonce cross-binding, key-id mismatch, exact 64-byte signature length, timestamp positivity/ordering, indefinite-length text/byte strings, simple-value type mismatches (true/null), overlong integer encodings, payload-as-text, content-type context mismatch, untagged COSE_Sign1, high-S complement signatures, trailing bytes on COSE_Sign1, request-id-as-bstr, family-id-as-integer, role-as-integer, zero R/S signature components, negative timestamps, empty protected headers, empty content-type, wrong COSE tags, content-type-as-bstr, empty payloads, wrong curve, large/oversized timestamps, missing x-coordinate, mutated content-type media type, non-empty unprotected headers, missing y-coordinate, key-type-as-text, short signatures, algorithm-as-positive-integer, payload-as-integer, key-id-as-integer, role-as-float, protected-header-as-text, signature-as-text, extra map label, indefinite-length COSE_Sign1 array, role-as-bstr, timestamp-as-text, nested-coordinate-as-text, payload-as-null, signature-as-null, key-id wrong length, family-id-as-bstr, nonce-as-float, algorithm-as-float, version-as-boolean, and nested-kty-as-negative; not production parser/verifier. |
| Gradle Wrapper | Present | Official Gradle 8.13 wrapper checked in (gradlew, gradlew.bat, wrapper jar + properties with pinned SHA-256) |
| Room migration fixtures + MigrationTestHelper | Partial | Historical schemas v1–v7 checked in; MigrationTestHelper instrumentation covers upgrades to v7 with row preservation, indices, uniqueness, and FK cascade. KVM enabled; storage-instrumentation green. |
| Production E2EE / P2P / network / revocation / recovery | Not implemented | Explicitly out of scope until protocol review gates close |

## CI evidence

- Android CI runs on recent heads of `develop/agent-ready` completed successfully (verify + storage-instrumentation) after nonce cross-binding/key-id fixtures. Unit-test reports continue to be uploaded on every verify run. Next run after family-id-as-bstr / nonce-as-float / algorithm-as-float fixtures expected green.
- Prior role-as-bstr / timestamp-as-text / null-payload, key-id type / role float / indefinite-array, missing-y-coordinate / wrong-kty / short-signature, wrong-curve / large-timestamp / mutated-content-type, content-type-as-bstr / empty-payload, empty content-type / wrong tag, negative timestamp / empty protected, request-id type / zero-component, indefinite-nonce hex-pattern, high-S/trailing-byte and hex-pattern fixture failures were fixed. Prior empty-nonce fixture failure (run #640) was fixed. Prior run [#588](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/47187662868) was fully green after KVM enablement.
- Room remains v7. ADR 0006 / 0008 / 0012 implementation gates remain closed.
- Authorization remains fail-closed. No lost-key replacement.

## Next priorities

1. Continue protocol-review support (cross-binding, additional schema-rejection cases, high-S policy fixtures, type mismatches).
2. Advance any remaining storage instrumentation / MigrationTestHelper coverage (ADR 0009/0014) without unapproved v8.
3. Security hardening of enrollment codecs/verifiers (canonical Base64URL, P-256, replay, parsers).
4. Keep Room v8 implementation blocked pending ADR gates.

## 2026-12-07 updates

- Added family-id-as-bstr, nonce-as-float, algorithm-as-float, version-as-boolean, and nested-kty-as-negative self-checks.
- Added role-as-bstr, timestamp-as-text, nested-coordinate-as-text, payload-as-null, signature-as-null, and key-id wrong-length self-checks.
- Added key-id-as-integer, role-as-float, protected-header-as-text, signature-as-text, extra-map-label, and indefinite-length-array self-checks.
- Added missing-y-coordinate, key-type-as-text, short-signature, algorithm-as-positive-integer, and payload-as-integer self-checks.
- Added wrong-curve, large-timestamp, missing-x-coordinate, mutated-content-type, and non-empty-unprotected-header self-checks.
- Added content-type-as-bstr and empty-payload self-checks.
- Added empty content-type and wrong COSE tag self-checks.
- Added negative timestamp and empty protected header self-checks.
- Added request-id-as-bstr, family-id-as-integer, role-as-integer, and zero R/S signature component self-checks.
- Corrected definiteNonce/indefiniteNonce constants in indefinite-string self-check so the substitution produces a distinct encoding and unit tests pass.
- Added high-S complement signature and trailing-byte self-checks on COSE_Sign1 objects.
- Corrected preferred HEX constants in indefinite-string/simple-value and signature-length/timestamp-order self-checks so substitutions produce distinct encodings and unit tests pass.
- Added overlong CBOR integer encoding, payload-as-text, content-type context mismatch, and untagged COSE_Sign1 self-checks.
- Previous indefinite-length text/byte string and simple-value (true/null) type-mismatch, signature-length (exact 64-byte) and timestamp positivity/ordering, nonce cross-binding, key-id mismatch, algorithm-mismatch (wrong alg in protected), request-id cross-binding, family-id cross-binding, applicant key ID wrong-length, signature-as-array, protected-as-map, short COSE_Sign1 array, wrong nested kty, outcome-mutation (APPROVED vs REJECTED), nested public-key-as-bstr, non-integer timestamp, invalid nested-decision, non-empty unprotected header, missing/wrong content-type, unprotected-as-array, indefinite-length map, signature-as-integer, non-bstr protected header, extra array-element, long-signature, wrong-tag, non-map payload, zero-timestamp, trailing-byte, algorithm/nonce alignment, missing-alg/short-signature, algorithm/signature/encoding, duplicate-label/missing-time, nested-key/range, empty-field/nested-structure, artifact-type/coordinate, length/type/high-S, cross-binding, and type-mismatch fixtures remain.
- Room remains v7. No production claims.
