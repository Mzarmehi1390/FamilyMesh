## 2026-12-01 — CI: update GitHub Actions to Node.js 24-compatible versions

- Bumped `actions/checkout` to v5, `actions/setup-java` to v5, and `gradle/actions/setup-gradle` to v5 in `.github/workflows/android-ci.yml` to clear the Node.js 20 deprecation warnings observed in recent runs.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on the new branch will re-run.
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

## 2026-12-01 — Fix COSE payload sketch self-check compilation

- Fixed unresolved `shr`/`and` on `Byte` in `CoseV2PayloadSketchSelfCheckTest` by converting CBOR major/info extraction to unsigned Int arithmetic. The pure-Kotlin decoder now compiles under the project's Kotlin version without experimental imports.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready re-ran and is green (latest successful run #46486956405).
- Integration candidate [PR #2](https://github.com/Mzarmehi1390/FamilyMesh/pull/2) remains Draft.
- Do not implement proposed v8 owner-ledger/FMJA1 digest or change expiry until ADR 0006/0008/0012 are explicitly approved.

# FamilyMesh Handover

Last synchronized: 2026-12-01
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Next exact engineering action

Confirm the CI Actions bump keeps Android CI green. Continue protocol-review support (independent second-implementation verification against the now self-checked complete tagged COSE_Sign1 targets, further cross-binding cases, or full schema freezes) and storage instrumentation gaps (further concurrency or isolation cases as designs allow) without claiming production COSE/E2EE/P2P. Keep v8 implementation blocked pending ADR gates.
