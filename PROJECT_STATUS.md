# FamilyMesh Project Status

Last verified: 2026-11-04
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Branch: `main`
Latest repository commit: `7112f0ae2bfbb36a37e186b3a9eb4775d3e81213` (historical schema audit documentation; latest successful full CI baseline remains run #176)
Protocol review drafts: ADR 0003 and ADR 0006 (proposals only; not production-approved)

## Overall state

Milestone 1 — Domain and identity is in progress. The Android foundation is
in place and a local manually transferred device-enrollment prototype now
reaches owner-side authenticated-device persistence.

Milestone 2 — Secure messaging foundations has its first accepted increment
(ADR 0015): pairwise P-256 ECDH agreement keys, HKDF-SHA-256 conversation
keys, AES-256-GCM message content, the `FMM1.` envelope, and a bounded
transport framing layer with a loopback transport. This is a library layer with
unit tests only.

This is not a production-ready messenger. There is no chat UI, no message
persistence, no radio transport, no relay, no synchronization, no forward
secrecy, no revocation, no recovery, and no production authorization.

## Work package classification

| Area | Status | Evidence / limitation |
|---|---|---|
| Native Android + Compose foundation | IMPLEMENTED_AND_TESTED | CI builds debug APK |
| Modular Gradle architecture | IMPLEMENTED_AND_TESTED | Seven modules present |
| Room / DataStore local storage | IMPLEMENTED_AND_TESTED | Room schema v12; DAO, resolver, and migration tests now run on the JVM with Robolectric (ADR 0023) |
| Android Keystore device signing | IMPLEMENTED_UNVERIFIED | P-256-only verification enforced; unit tests; device/API instrumentation pending |
| Signed enrollment proof | IMPLEMENTED_AND_TESTED | Bounded local codec and verifier tests |
| Local nonce replay protection | IMPLEMENTED_AND_TESTED | One database only; not distributed |
| Initial-owner trust bootstrap/pinning | IMPLEMENTED_AND_TESTED | Manual out-of-band fingerprint comparison |
| Signed owner decision | IMPLEMENTED_AND_TESTED | Service resolves the pin itself; tests reject missing, mismatched, and ambiguous pins |
| Applicant acceptance + owner finalization | IMPLEMENTED_AND_TESTED | Both signatures verified; local Room v7 record |
| Production membership authorization | PARTIAL | `LocalAuthenticatedMembershipResolver` resolves the pinned owner and finalized devices from this database; device-local view only, not globally current membership |
| Canonical COSE protocol | IN_PROGRESS | Draft v2 profile, one primitive known-answer fixture, schema-parity review, and source-backed v1 field inventory and v2 time/text proposal (including signed-event vs local-receipt semantics and pending-expiry lifecycle gap) documented; production implementation and independent interoperability validation not complete |
| Invitations / revocation / recovery | PARTIAL | Lifecycle, Room v10/v12 issuing and received stores, signed `FMIV1.` text, issuing screen, fingerprint-confirmed received invitations, `FMRC1.` claim issuance and owner-side check, and authorized local device removal; no enrollment hand-off, distributed revocation, key rotation, or recovery |
| E2EE messaging | IMPLEMENTED_AND_TESTED | ADR 0015/0024: P-256 ECDH + HKDF-SHA-256 + AES-256-GCM, `FMM1.` envelope with message and receipt content types, sealed delivery receipts; ADR 0025 ratchet chains are persisted and wired, so the pairwise key only seeds the chains; no DH ratchet or post-compromise recovery |
| BLE / Wi-Fi Direct / internet P2P / relay | PARTIAL | Loopback, BLE, and Wi-Fi Direct transports over one shared link codec; both radios are IMPLEMENTED_UNVERIFIED, and internet P2P and relay are absent |
| Cross-device synchronization | NOT_STARTED | Manual text transfer only; no message persistence |
| Message persistence and chat UI | PARTIAL | Room v8 store, send/receive pipeline, and a chat screen over the BLE runtime; the screen is UNVERIFIED and has no delivery-status surface yet |
| Owner decision ledger (ADR 0008/0012) | NOT_STARTED | Moved to a schema version after v8 by ADR 0016; approval gate unchanged |
| Gradle Wrapper | NOT_STARTED | CI installs Gradle 8.13 |
| Android instrumentation / device validation | PARTIALLY_VERIFIED | Historical DAO tests passed on API 34 in runs #172, #173, and #176; the emulator has not booted since, so CI now runs those tests on the JVM (ADR 0023); device runs remain outstanding |

## Latest verification

CI run [#41672460808](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41672460808)
completed successfully for the documentation baseline:
- `testDebugUnitTest`
- `assembleDebug`
- debug APK artifact upload

This is CI evidence only; it is not a production security review or device
instrumentation result. Documentation commits after the last verified baseline are not covered by
that successful run. The latest lifecycle-audit commit is 86cc551; Android CI
run #41677314967 was queued/in progress at the last check, so its result is
not yet confirmed.

## Immediate priority

Carry the accepted messaging foundation (ADR 0015) into the product: a BLE and
Wi-Fi Direct transport behind `MeshTransport`, a Room message store and
migration, the chat UI, and a verified membership resolver. Keep enrollment
protocol gates that do not block messaging open, and do not claim production
membership authorization, revocation, recovery, or forward secrecy.

## Protocol audit progress

- ADR 0008 proposes a separate owner-issued FMOD1 ledger. The existing
  `enrollment_decisions` table is applicant-side acceptance state and must
  not be repurposed. Proposed lifecycle states and exact-artifact matching
  at FMJA1 finalization are documented; no runtime/schema change has been
  made. Expiry policy remains unresolved under ADR 0006.

- ADR 0007 traces the separate applicant and owner Room stores. Applicant-side
  decision import and owner-side finalization use independent local rows; the
  apparent same-database conflict is not real. A separate owner-inbox gap is
  confirmed: issuing FMOD1 does not persist/update owner-side status, so
  rejected requests remain shown as awaiting review. Proposed remediation
  and integration/Room instrumentation tests are documented; no runtime
  change has been made.

- Four signed v1 envelope decoders enforce canonical unpadded Base64URL.
- All four signature verification paths reject non-P-256 EC keys.
- Custom fixed-order payloads remain non-COSE and are not approved as the
  production wire format.
- Current key IDs are domain-separated SHA-256 fingerprints over X.509 SPKI;
  JCA ECDSA signatures remain DER encoded.
- Nonce replay storage is atomic but installation-local.
- ADR 0003 provides a concrete draft profile for COSE v2; it is not yet an
  accepted production protocol.


## Room validation and expiry-policy update — 2026-11-03

- ADR 0009 documents the verified Room schema v7 migration chain and the
  missing SQLite instrumentation coverage in CI. It proposes, but does not
  implement, an additive v7 → v8 migration for a future owner-issued
  decision ledger.
- ADR 0006 now explicitly compares owner-receipt-deadline and signed-event-
  deadline expiry policies, including offline-delivery consequences and
  required product/security decisions. Neither policy is selected.
- Corrected the malformed T3 formatting in ADR 0006.
- ADR 0009 CI #41678430461 and Work Log CI #41678451624 passed. The ADR 0006
  clarification is a newer commit and its CI result remains to be checked.
- No runtime, Room schema, protocol, or v1 expiry behavior changed.


## Enrollment clock trust-boundary audit — 2026-11-03

- ADR 0010 documents source-backed clock flow: enrollment services accept caller-supplied `nowEpochMillis`, and current Compose call sites pass the mutable device wall clock.
- The service boundary does not establish that this value is fresh, rollback-resistant, or captured at the actual receipt boundary. This is not evidence of arbitrary user text input at current UI call sites; it is an API trust-boundary limitation.
- Signed event time remains distinct from local receipt/recording time. A plain clock wrapper improves consistency/testability but is not a tamper-resistance mechanism.
- ADR 0006 expiry semantics remain unresolved. No runtime, protocol, or Room schema change was made.
- CI #41680089589 (ADR 0006 clarification) and #41680127933 (Work Log) passed. ADR 0010 commit: `0d7271217f308d7f854555bc7b5871b5628550a8`.


## Finalization replay exactness audit — 2026-11-03

- ADR 0011 documents a confirmed idempotency/result-integrity gap in the owner finalization fast path: current replay matching uses applicant key ID plus signature bytes before validating the complete FMJA1 artifact.
- Existing membership rows do not preserve the exact FMJA1 artifact or its complete-payload digest. A changed envelope retaining the same key ID/signature can therefore be reported as `ALREADY_FINALIZED`; this does not create a second membership row, but does not establish exact replay.
- Proposed remedy is to persist a canonical artifact/digest atomically for new records and define fail-closed or explicit legacy behavior for older rows. No runtime or Room schema change was made.
- ADR 0011 commit: `ede1f826b2a612e32173dc8050b34f7ea6766770`; CI pending.


## Unified Room v7-to-v8 enrollment persistence design — 2026-11-03

- ADR 0012 coordinates two proposed additive schema changes in one v7 → v8 migration: a separate owner-issued decision ledger and a nullable exact-FMJA1 replay digest on authenticated device rows.
- The replay digest is SHA-256 over a domain-separated, canonical re-encoding of the complete FMJA1 envelope, including nested FMOD1 and all applicant acceptance fields. It is an idempotency identifier only; all first-time cryptographic and owner-ledger verification remains mandatory.
- Existing v7 finalized rows must retain NULL replay digest because the complete original FMJA1 artifact cannot be reconstructed. They must not receive exact-replay success based on partial legacy fields.
- ADR 0009 now links the unified migration and adds its exact-replay/legacy-row test requirements.
- No runtime, database schema, protocol, or expiry-policy changes were made. ADR 0008 approval and ADR 0006 policy resolution remain separate gates.
- ADR 0012 commit: `cd1b3316fe14c572ae06f5c8ad3f53d29cd45212`; ADR 0009 coordination commit: `c086128f9f1ee2f0f98197f34d20b1edc375e19d`. CI pending.


## Owner decision issuance consistency audit — 2026-11-03

- ADR 0013 confirms owner FMOD1 issuance is currently transient in Compose and not persisted as an authoritative owner decision.
- The owner can issue distinct opposite decisions for the same pending request. Owner-side FMJA1 finalization verifies the nested decision signature and request binding but does not compare it with a durable owner-issued artifact. A previously signed approval may therefore still finalize while a later rejection has also been issued.
- Applicant-side decision import deletes only the applicant installation's pending row; it does not synchronize the owner installation.
- Required future invariant: one durable authoritative FMOD1 per family/request; exact reissue returns stored artifact; conflicting issuance fails; finalization requires exact match to the stored approval. This is distinct from ADR 0011/0012 exact-FMJA1 replay identity.
- No runtime/schema/protocol/crypto/transport changes. ADR 0008 approval and ADR 0006 expiry policy remain gates.
- ADR 0013 commit: `99df7d830ca6cad0d3c54723de7c262041160b6d`. CI pending.


## Enrollment persistence test-coverage audit — 2026-11-03

- ADR 0014 records that current CI runs `testDebugUnitTest` and `assembleDebug` only; no instrumentation or Room migration suite is executed.
- `:core:storage` currently has no test/androidTest source sets or test dependencies. Room schema export is disabled.
- Existing enrollment service tests use fake repositories. They validate domain/service behavior but do not exercise SQLite transactions, rollback, concurrent uniqueness, foreign keys, migrations, or database reopen durability.
- ADR 0014 proposes staged Room DAO tests, historical migration fixtures, emulator instrumentation, and a separate CI instrumentation job. No test infrastructure or CI changes have yet been made.
- Five CI runs for ADR 0013 and its coordinated docs all succeeded: #41689232031, #41689300728, #41689312246, #41689319946, #41689327795.
- No runtime, Room schema, protocol, crypto, or transport changes. ADR 0008/0012 approval and ADR 0006 expiry-policy resolution remain gates for persistence implementation.


- Follow-up test gap: concurrent applicant imports of the same signed FMOD1 with different local receipt times may return one success and one conflict because the Room entity equality includes observer-only `recordedAtEpochMillis`. ADR 0014 now requires an explicit idempotency decision and deterministic concurrency test; no behavior was changed.


## Initial Room DAO instrumentation baseline — 2026-11-03

- Added `:core:storage` Android instrumentation configuration and a real Room/SQLite test fixture.
- Added DAO tests for nonce replay rejection, applicant decision recording and conflict/replay behavior, and owner finalization and conflict/replay behavior.
- Added a separate emulator-backed CI job that runs `gradle :core:storage:connectedDebugAndroidTest` and uploads reports on success or failure.
- This is an initial baseline, not complete migration validation: historical migration fixtures, injected rollback failures, concurrent same-artifact import races, and close/reopen durability are still outstanding.
- Commits: storage test configuration `3b38a2a1`; CI job `e94f00e9`; DAO tests `5868c4a0`. CI runs #41691001137, #41691009090, #41691021028 were queued/in progress at update time.
- No production runtime, schema, protocol, crypto, or transport behavior changed.


- The initial Room suite has since been expanded with transaction rollback verification (failed pending insert must roll back nonce consumption) and file-backed database close/reopen durability. These tests are awaiting the latest emulator CI result.


## Room instrumentation CI follow-up — 2026-11-04

- Latest main commit at review: `e945b8774d8d43d8426e8f2c2f4f541800d1d2cb`.
- CI run #41697147520: `verify` passed (unit tests, debug APK assembly, artifact upload); `storage-instrumentation` failed before invoking Gradle because API 34 emulator never reported `sys.boot_completed` and the runner ended with `Timeout waiting for emulator to boot`.
- The API 34 attempt used Google APIs / x86_64 / Pixel 2 / SwiftShader, with a 600-second boot timeout. Logs show repeated ADB exit-code-1 polling after the emulator launch. No instrumentation report was produced; this is infrastructure failure, not a test assertion failure.
- Run #41696869594 on the preceding API 34 configuration failed at the same emulator boot boundary. Run #41697076341 for commit `98c1409b` was cancelled when the next main push arrived; this is consistent with a newer run superseding it and is not evidence of a CI test defect.
- Six Room DAO instrumentation tests are now present, including SQLite device-key uniqueness and family foreign-key cascade coverage. None has yet been executed successfully on an emulator.
- No runtime, Room schema, protocol, cryptography, or transport behavior changed. The latest successful verification is limited to the `verify` job; instrumentation remains unverified.


## Room instrumentation and schema export — 2026-11-04

- CI run #41813611838 (run #172), commit `668542632261dac50d98915e76765a5125a4c76f`: both `verify` and `storage-instrumentation` succeeded.
- The emulator executed all six `:core:storage` DAO instrumentation tests: 6/6 completed, zero skipped, zero failed. This is the first successful runtime execution of the six-test suite.
- The previous instrumentation failure was a missing `androidx.test.runner.AndroidJUnitRunner` class. Added the explicit `androidx.test:runner:1.7.0` catalog entry and `:core:storage` androidTest dependency. Commits: `c461e9b24ec5023351bb921547f47a3d76503d87`, `668542632261dac50d98915e76765a5125a4c76f`.
- Room schema export is enabled and KSP generation now runs explicitly with `--rerun-tasks`. Run #41818762325 (run #173), commit `da5e86a94937fcbbc9d0a221b8a2d0c091a50358`, completed the verify job successfully and uploaded `room-schema-snapshot` artifact #13316525198. The instrumentation job was still in progress at this update.
- Inspected the downloaded artifact: it contains `com.familymesh.core.storage.family.FamilyMeshDatabase/7.json`, Room schema version 7, identity hash `3d3bfeb59dfda625d9f6664d1c39765b`. The snapshot lists eight entities, including `authenticated_family_devices`, with its unique composite index on `familySpaceId, deviceKeyId`; family-owned tables declare cascade foreign keys where present.
- This verifies the current v7 exported schema only. It does not create or validate historical schema fixtures for versions 1–6, and it does not prove migration correctness.
- No runtime behavior, Room entities/schema version, protocol, cryptography, expiry policy, or transport semantics were changed. Historical migration fixtures and the approved-design gates remain outstanding.


## Room CI and migration-fixture progress — 2026-11-04

- Run [#41818762325](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41818762325) (#173), commit `da5e86a94937fcbbc9d0a221b8a2d0c091a50358`, completed **both** `verify` and `storage-instrumentation` successfully. The downloaded instrumentation XML reports 6 tests, 0 failures, 0 errors, 0 skipped.
- Run #173 instrumentation artifact #13317910182 confirms all six DAO cases ran on API 34; total test time was 72.646 seconds.
- Run [#41819471027](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41819471027) (#175), commit `b0879b22cf97295109a35c5388c43feb0105a346`, passed `verify` and generated/uploaded schema v7. Its instrumentation attempt timed out while waiting for the emulator to boot; Gradle did not execute. The failed job was re-run independently; the retry is currently in progress.
- The current v7 schema artifact remains a verified snapshot, not a historical migration fixture. The manual historical export workflow for versions 1–7 is committed but has not yet been dispatched.
- No runtime, database schema version, protocol, cryptography, expiry policy, or transport behavior changed.


## Room CI confirmation — run #176 — 2026-11-04

- Run [#41828148184](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41828148184), commit `f2b2988b0a4ffd83784cd3f87b2f2c0fd2a0e082`, completed both `verify` and `storage-instrumentation` successfully.
- Downloaded instrumentation artifact #13325065058 and inspected its JUnit XML directly: suite `EnrollmentNonceDaoInstrumentedTest`, API 34 emulator, 6 tests, 0 failures, 0 errors, 0 skipped; suite time 129.86 seconds.
- All six DAO cases executed, including nonce rollback, database close/reopen durability, authenticated-device uniqueness, and family cascade.
- The earlier emulator boot timeout in run #175 was transient; run #176's complete instrumentation job passed. Historical Room schema fixtures and migration validation for v1–v7 remain outstanding.
- No runtime, Room entity/schema version, protocol, cryptography, expiry policy, or transport behavior changed.


## Historical Room schema artifact audit — 2026-11-04

- Downloaded and parsed all seven historical Room schema JSON artifacts from workflow run #41864521401. Versions 1–7 each contain one matching JSON file; identity hashes and entity sets are recorded in `docs/architecture/room-historical-schema-audit.md`.
- The entity progression is 2→3→4→5→6→7→8 entities, matching the documented migration additions. Columns, affinities, nullability, primary keys, indexes, and foreign keys were inspected. In particular, v5 `trusted_initial_owners` has no FK, matching its historical entity definition.
- The exported schema metadata is consistent with the source migration chain. This does not yet prove SQLite migration execution or row preservation.
- No migration test fixtures have yet been checked into `core/storage/schemas`; no MigrationTestHelper suite has been run. Room remains v7.
- Next: refresh terminal status of all seven export jobs, check in authentic fixtures, add migration tests from versions 1–7, and run them on API 34. Do not implement v8 until the existing ADR approval gates are satisfied.



## Messaging foundation implemented — 2026-12-09

- ADR 0015 is accepted by the project owner and records the messaging-scope
  decisions: pairwise conversations, a separate P-256 ECDH agreement key with
  a signed binding to the device signing key, HKDF-SHA-256 key derivation
  (RFC 5869 A.1 and A.3 known-answer tests), AES-256-GCM with a
  header-bound associated data, the bounded canonical `FMM1.` envelope, a
  five-minute future / thirty-day age acceptance window, and a bounded frame
  layer with 512-byte chunks and 128 KiB maximum transfer.
- New modules `:core:crypto` and `:core:transport`; new pairwise conversation,
  message, delivery-state, and repository contracts in `:core:common`.
  `CanonicalBase64Url` and `P256PublicKeyParser` are now shared across
  modules instead of being module-internal.
- Unit tests cover KDF vectors, derivation symmetry and domain separation,
  AEAD tamper and wrong-key rejection, envelope canonicality and trailing
  data, seal/open round trip, signed agreement-key binding, frame
  fragmentation and reassembly, and the loopback transport.
- Not implemented: chat UI, Room conversation/message tables (schema stays
  v7), BLE or Wi-Fi Direct radio, relay, ratchet/forward secrecy, key
  rotation on membership change, verified membership resolver, revocation,
  recovery.
- The agreement-key implementation is IMPLEMENTED_UNVERIFIED: no Android
  instrumentation has run for Keystore ECDH.
- No CI run or local Gradle run has executed for these commits yet; no test
  or build result is claimed. `gradle testDebugUnitTest` and
  `gradle assembleDebug` must pass before this increment is recorded as
  verified.



## Message store and pipeline implemented — 2026-12-09

- ADR 0016 is accepted. Room version 8 adds `conversations`,
  `chat_messages`, and `peer_agreement_keys` with an additive `7 → 8`
  migration; the ADR 0008/0012 owner decision ledger moves to a later schema
  version and its approval gate is unchanged.
- `MessagingDao`, `RoomMessagingRepository`, and
  `RoomPeerAgreementKeyRepository` implement the pairwise conversation,
  message, delivery-state, and verified-peer-key contracts. A second
  agreement key for one peer is a conflict, never an overwrite; a repeated
  message ID never creates a second row.
- `:core:messaging` adds `MessageSendService` (seal, store `QUEUED`, offer
  bytes, record `SENT`/`FAILED`) and `MessageReceiveService` (malformed
  payload, other family, transport peer mismatch, wrong recipient, send-time
  window, replay, unknown peer, authentication), plus
  `AgreementKeyAcceptanceService` and `MessageAcceptancePolicy`.
- The loopback transport now reassembles frames before delivering a payload,
  so the transport contract promises one complete payload per transfer.
- New unit tests: acceptance policy, full seal/send/receive/store round trip,
  replay refusal, unknown peer, stale send time, wrong recipient, queued
  offline send. New instrumentation tests: messaging DAO behavior and
  migration coverage for start versions `1..8`.
- Verified: nothing yet. No CI run and no emulator run has executed for these
  commits. `gradle testDebugUnitTest`, `gradle assembleDebug`, and
  `gradle :core:storage:connectedDebugAndroidTest` must pass before this is
  recorded as verified.
- Not implemented: chat UI, radio transport, retry worker, membership
  resolver, invitations, removal, revocation, recovery, ratchet.


## BLE transport implemented — 2026-12-09

- ADR 0017 selects Bluetooth Low Energy as the first real link behind
  `MeshTransport`: one GATT service with a readable identity characteristic
  and a writable inbound characteristic, BLE advertising and scanning, and a
  link registered under the peer's device key ID read from the identity
  characteristic.
- `BleLinkCodec` wraps each chunk with the claimed sender device key ID in a
  bounded link frame. The claim is untrusted; the receive pipeline compares
  it with the envelope sender and authenticates the content.
- Bluetooth permissions (`BLUETOOTH_SCAN` with `neverForLocation`,
  `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`) and a non-required
  `bluetooth_le` feature are declared. Without permissions, or with a
  disabled adapter, `start()` reports `FAILED` and sends report
  `PeerUnavailable`.
- `AgreementKeyBindingTextCodec` (`FMAB1.`) shares a signed agreement-key
  binding out of band, so two devices can exchange the key the pairwise
  conversation needs.
- Tests added: link-claim round trip, Persian peer identity, version,
  truncation, trailing data, and invalid identity length; plus the `FMAB1.`
  round trip with signature verification.
- BLE is IMPLEMENTED_UNVERIFIED: GATT discovery, MTU handling, write
  serialization, and the Android 12+ permission flow have not run on a device
  or an emulator.
- Still missing: Wi-Fi Direct link, chat UI, retry worker, membership
  resolver, invitations, removal, revocation, recovery, ratchet.


## Chat screen wired to the mesh runtime — 2026-12-09

- `FamilyMeshApp` replaces the bare home screen as the activity root: the
  setup/enrollment screen stays the default view, and one button opens the
  family chat screen.
- `MeshRuntime` owns the single BLE transport of the installation. It is
  created on first start because the transport needs the local device key ID,
  which only exists after identity setup. It builds the send and receive
  services over the same transport and repositories.
- `FamilyMeshMessagingScreen` shows the radio state and requests
  `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`, and `BLUETOOTH_CONNECT` at the UI
  boundary. It lists the family spaces, the authenticated devices of the
  selected family, the conversations and messages, and provides:
  - own agreement-key creation and an `FMAB1.` copy box;
  - peer `FMAB1.` import, verified against the authenticated-device signing
    key before it is stored;
  - a send box that reports `SENT`, `QUEUED`, or a refusal.
- Inbound transfers are collected from the transport and handed to the
  receive service for the selected family; stored messages appear through the
  Room flow.
- Untouched by this increment: identities, enrollment, permissions prompts
  beyond Bluetooth, localization, and layout polish.
- A queued outgoing message can be re-offered with its existing message ID
  once the peer is reachable (`MessageDeliveryService`); the receiver's
  dedupe still matches, and the stored send time is unchanged.
- Delivery is still not confirmed by the peer: `SENT` means the transport
  accepted the bytes, and there is no acknowledgement envelope yet.


## Queued-message flush and device-local membership resolution — 2026-12-09

- `MessageDeliveryService.flush` re-offers queued outgoing messages with
  their existing message ID, keeps the stored send time, stops at the first
  message the transport cannot accept, and reports how many were sent, failed,
  and remain. The chat screen shows the queued count and a retry button.
- ADR 0018 accepts `LocalAuthenticatedMembershipResolver`: the pinned initial
  owner resolves as `OWNER`, a finalized authenticated device resolves to its
  recorded role, and anything else returns `null`. Blank identifiers, an
  unknown device, another family, and an unparseable role all fail closed.
- This resolver is a device-local view. It does not know about a removal,
  ownership transfer, or role change made on another installation, and it is
  not used by the message layer.
- Tests added: pipeline flush after the peer becomes reachable, flush refusal
  without a peer key, and instrumentation coverage for the owner, member,
  unknown-device, and other-family cases.
- Verification status: CI run for the messaging foundation failed at
  `:core:transport:compileDebugKotlin` on a wrong BLE import; that import is
  fixed. No result is claimed for the current commit.


## Invitation lifecycle domain implemented — 2026-12-09

- ADR 0019 accepts the invitation domain: a bearer offer bound to one family
  and one proposed role, with a creation time, an expiry of at most seven
  days, and a terminal state.
- `InvitationLifecyclePolicy` computes expiry from the caller's clock at use
  time, allows exactly one redemption, refuses an expired or revoked
  invitation, and rejects an inconsistent record at construction.
- The inviter's authority must still be checked through
  `FamilyAuthorizationService`; redemption persistence is not authorization.
- Not implemented: Room persistence (schema v9), invitation text encoding,
  redemption UI, and the transition from a redeemed invitation to an
  enrollment request.
- Verification status: no CI run, emulator run, or device run. The screen
  compiles against unchanged module APIs, but neither the UI nor the BLE path
  has executed.
- Still missing: Wi-Fi Direct link, retry worker, delivery-status surface,
  membership resolver, invitations, removal, revocation, recovery, ratchet.


## Invitation persistence — 2026-12-09

- Room version 9 adds `family_invitations` with an additive `8 → 9`
  migration. `InvitationDao` performs redemption in one transaction: it reads
  the row, applies `InvitationLifecyclePolicy`, and updates only while the
  state is still `PENDING`, so two devices cannot consume one invitation.
- `RoomInvitationRepository` implements the contract, refuses an invitation
  lifetime longer than the accepted seven days, and maps the DAO codes to
  typed redemption results.
- Instrumentation tests cover single redemption, expiry, revocation, an
  unknown invitation, an oversized lifetime, and family-delete cascade. The
  migration test now covers start versions `1..9`.
- Not implemented: invitation text encoding, redemption UI, and the hand-off
  from a redeemed invitation to an enrollment request.
- Verification status: the previous verify job failed at
  `:core:transport:compileDebugKotlin` because
  `BluetoothLeAdvertiser.startAdvertising` returns nothing, so the boolean
  check was invalid. It now observes `AdvertiseCallback.onStartFailure`. No
  green result is claimed for this commit.


## Signed invitation text and invitation screen — 2026-12-09

- ADR 0020 adds `SignedFamilyInvitation`: the inviting device signs the
  invitation ID, family, proposed role, validity window, and its own device
  key ID. `FamilyInvitationVerifier` needs a signing key from a trusted
  record, and authority to invite stays a separate
  `FamilyAuthorizationService` check.
- `SignedFamilyInvitationTextCodec` (`FMIV1.`) uses the same canonical,
  bounded envelope family as the rest of the protocol and rejects padding,
  another version, unknown roles, truncation, and trailing bytes.
- `FamilyMeshInvitationsScreen` creates and signs an invitation for the
  selected family and role, copies the text, lists invitations with their
  effective state, and revokes a pending one. It states that the text is not
  encrypted and that redeeming it does not enroll a device yet.
- Tests added: signature verification, a changed validity window, another
  signing key, a malformed signing key, the text round trip, and padded or
  truncated text.
- Verification status: the verify job failed on
  `BleLinkCodecTest.rejectsTruncatedOrTrailingBytes`, which expected an
  `IllegalArgumentException` for a truncated frame that surfaces as an
  `EOFException`. The test is fixed; no green result is claimed yet.


## Received-invitation acceptance — 2026-12-09

- `InvitationAcceptanceService` decodes an `FMIV1.` text, verifies the
  inviter signature against a trusted signing key, requires the expected
  family space, and refuses an expired or revoked offer with a typed result.
- It proves that the inviting device signed this offer inside this window. It
  does not prove current membership, does not prove authority to invite, and
  does not enroll a device.
- Tests added: acceptance, another family, expiry, another signing key, and
  text that is not an invitation.
- CI status at this point: `core:common`, `core:identity`, `core:crypto`,
  `core:transport`, and `core:messaging` compile and their unit tests pass.
  `:app:compileDebugKotlin` failed on a missing `MeshRuntime` import in the
  Koin module; that import is added and the next run is pending.


## Authorized local device removal — 2026-12-09

- ADR 0021 adds `DeviceRemovalService`: the acting device must resolve as a
  member allowed to `REVOKE_MEMBER`; a denied or unverified actor changes
  nothing, the pinned initial owner cannot be removed, and self-removal is
  refused.
- On success the authenticated-device record, the stored peer agreement key,
  the conversation with its messages, and both ratchet chains for that peer
  are removed from this installation.
- The chat screen offers a removal action per authenticated device and shows
  the typed outcome.
- This is a local removal. It does not reach other installations or the
  removed device, and it is not a distributed revocation; key rotation after
  removal is not implemented.
- Tests added: owner removal with cleanup, a regular member refused,
  unverified actor refused, protected owner, self-removal, missing target, and
  another family.


## Invitation onboarding ceremony — 2026-12-09

- ADR 0022 is accepted. `FMIV1.` now carries the inviter's signing public
  key, and `FamilyInvitationVerifier.verifySelfConsistent` checks that the key
  matches the claimed device key ID and that the signature holds, using only
  the text.
- `FamilyInvitationVerifier.verify` requires the embedded key to equal a key
  the caller already trusts. `InvitationAcceptanceService` accepts a text
  without a trusted key only with `requiresFingerprintConfirmation`, and it
  returns the fingerprint for the out-of-band comparison.
- The invitation screen shows the inviter's fingerprint when it creates an
  invitation.
- Not implemented: the received-invitation table (schema v10) with its
  confirmation flag, the redemption screen, and the invitation reference in
  the enrollment request and owner decision. That last part touches the
  reviewed enrollment protocol.
- CI status: `verify` passed on `683f198`. The `google_apis` emulator image
  failed to boot again, so the storage job now uses an automated-test image;
  the first run with it and the removal/onboarding increments is pending.


## Room tests moved to the JVM — 2026-12-09

- ADR 0023: the five storage tests (`EnrollmentNonceDao`, `MessagingDao`,
  `InvitationDao`, `LocalMembershipResolver`, and the migration suite) moved
  from `src/androidTest` to `src/test` and run with Robolectric at API 34.
- `unitTests.isIncludeAndroidResources` is enabled for `:core:storage`, the
  exported schema directory is on the test classpath, and Robolectric plus
  `androidx.test:core` are test-only dependencies.
- The emulator job is removed from `android-ci.yml`. It had failed before
  Gradle ran in every attempt since run #176, first on `google_apis` and then
  on `aosp_atd`, so the migrations were never executed.
- What this proves: the migrations from versions `1..9`, the DAO constraints,
  cascades, transactions, and expiry rules now execute as real SQLite on every
  push. What it does not prove: device-specific behaviour, Keystore, BLE,
  performance, or a different SQLite build.


## Received invitations stored after fingerprint confirmation — 2026-12-09

- Room version 10 adds `received_invitations`, keyed by family and invitation,
  with no foreign key to `family_spaces`: an invitee has no row for that
  family yet. A stored record survives family deletion and is deletable.
- `InvitationOnboardingService` inspects an `FMIV1.` text, requires the typed
  fingerprint to match the signing key, and only then stores the record. An
  identical replay is idempotent; a different record for the same invitation
  is a conflict.
- The invitations screen can paste and inspect a text, shows the family, the
  proposed role, and the inviter fingerprint, stores it after confirmation,
  and lists or deletes stored records. It states that storing does not enroll
  a device.
- Tests added: received-invitation store, replay, conflict, deletion, and
  survival of family deletion, plus onboarding acceptance, fingerprint
  mismatch, empty fingerprint, expiry, and conflict. The migration test now
  covers versions `1..10`.
- The Room schema fixtures are copied into the generated debug assets after
  KSP wrote them, because Robolectric reads the debug assets rather than the
  test source set.
- Still missing: the invitation reference in the enrollment request and the
  owner decision, distributed revocation, key rotation, and recovery.


## Sealed delivery receipts — 2026-12-09

- ADR 0024: the `FMM1.` header now carries a content type (`MESSAGE` or
  `RECEIPT`) inside the authenticated header, so it cannot be changed without
  breaking decryption.
- A receipt is a second sealed envelope whose plaintext names the family, the
  message ID that arrived, and when it was stored. `MessageReceiptService`
  sends it, and `MessageReceiveService` applies it: the sender marks its own
  stored message `DELIVERED`.
- Receipts go through every envelope check: canonical text, family, transport
  peer identity, recipient device, time window, verified peer agreement key,
  and authentication. A receipt for an unknown message, another family, or a
  message this device did not send is refused.
- The chat screen sends a receipt for every stored message, so `DELIVERED`
  now means the peer stored it. It still does not mean a person read it.
- Tests added: message → receipt → `DELIVERED`, an unknown receipt target
  refused, and the envelope round trip preserving the content type.
- `verify` passed on `a137fb5`: all unit tests, the debug APK, and the
  migrations from versions `1..10` on the JVM.


## Background retry pass for queued messages — 2026-12-09

- `MessageDeliveryService.flushAll` walks every known conversation and
  re-offers its queued messages; a peer whose agreement key is unknown is
  skipped instead of blocking the pass.
- `MeshRuntime` runs that pass every 30 seconds while the transport is
  started and cancels it on stop, so a queued message leaves the queue once
  the peer becomes reachable.
- `MessagingRepository` gained `listConversations` and the messaging DAO the
  matching query.
- Tests added: the retry pass leaves a message queued while the peer is
  unreachable and sends it once both transports are running.
- `verify` passed on `48bed61`, the delivery-receipt increment.


## Forward-secret message key core — 2026-12-09

- ADR 0025 accepts a symmetric ratchet: one chain per direction seeded from
  the pairwise key, a message key used once, and a chain step that makes the
  old key unrecoverable.
- `SymmetricRatchet` implements direction chains, message keys, chain steps,
  the 256-counter skip bound, and defensive copies. Skipped message keys are
  discarded, so an out-of-order message beyond the skip is refused instead of
  rewinding the chain.
- Not wired yet: the envelope does not carry a counter, the chain state is not
  persisted, and the services still use the static conversation key. This ADR
  claims no runtime forward secrecy.
- Still absent: a Diffie-Hellman ratchet (post-compromise recovery), key
  rotation on device removal, and chain persistence (Room v11).


## Ratchet chains persisted and used — 2026-12-09

- Room version 11 adds `conversation_chains` keyed by family, peer, and
  direction, with an additive `10 → 11` migration and a cascade from the
  family.
- `ConversationRatchetService` seeds both directions from the pairwise key,
  seals each message with the chain message key at the chain counter, then
  rewrites the chain. Opening advances to the envelope counter, rewrites the
  chain, and refuses a message whose key was already discarded.
- A missing or unreadable chain state fails with `RatchetException`; the
  service never falls back to the static key.
- Tests: two devices sealing and opening through their chains, a message
  behind the chain, the skip bound, independent directions, and the DAO
  insert-once, separate-direction, update and delete paths. The migration test
  now covers versions `1..11`.
- Not wired: `MessageSendService`, `MessageReceiveService`, and
  `MessageReceiptService` still use the static conversation key, so runtime
  forward secrecy is not claimed yet.


## Send and receive through the ratchet — 2026-12-09

- The send, receive, and receipt services accept an optional ratchet service
  and use it when the runtime provides one; a caller without it keeps the
  static path, which is what the older unit tests exercise.
- `MeshRuntime` builds the three services with the ratchet, and Koin provides
  the chain repository and the ratchet service. The app therefore seals and
  opens through the per-direction chains.
- A message behind the chain is a typed receive result (`MessageKeyDiscarded`)
  and any ratchet failure maps to `KeyUnavailable`; there is no silent
  fallback to the static key.
- Still not claimed: post-compromise recovery, key rotation after a device
  removal, and any recovery flow.
- Verification status: the ratchet tests failed twice on my own expectation
  that a message key comes from the counter-zero chain; the tests now advance
  the chain to the counter. This run is pending.


## Removal clears the ratchet chains — 2026-12-09

- `DeviceRemovalService` takes an optional `ConversationChainRepository` and
  deletes both chains of the removed peer together with its record, key, and
  conversation. Koin passes the Room-backed chain repository.
- The removal test now asserts the chain deletion as well.
- This still does not rotate the chains of the remaining peers, so a removed
  device that kept its old chain state can still read messages sealed before
  the removal. Rotation remains an open item.
- Verification status: the previous run failed on two fixtures (a chain row
  needs its family row, and a message key belongs to the chain state at its
  counter); both are fixed and the run is pending.


## Invitation claims and chain cleanup — 2026-12-09

- `SignedInvitationClaim` (`FMRC1.`) binds one invitation to one enrollment
  request: it carries the exact invitation text, the request ID, the family,
  and the applicant, and the applicant signs all of it. The enrollment
  request payload is unchanged.
- `InvitationClaimVerifier` accepts a claim only for the exact pending
  request, its family and applicant, an invited role equal to the requested
  role, a valid window, and the applicant signature.
  `InvitationClaimAcceptanceService` then resolves the inviter through
  `FamilyAuthorizationService` with `CREATE_INVITATION` and refuses an
  inviter without that authority.
- `DeviceRemovalService` now also deletes both ratchet chains of the removed
  peer, together with its record, key, and conversation.
- Tests: claim verification (request, family, role, applicant, expiry, a
  changed text, text round trip), the owner-side acceptance service (verified,
  missing request, unauthorized inviter, role mismatch, wrong signature), and
  the chain deletion on removal.
- Still missing: the UI that issues a claim, the owner decision payload
  reference, removal propagation, and recovery.



## Invitation claim carriage end to end — 2026-12-10

- ADR 0026 records two blockers found while wiring ADR 0022's claim: the
  applicant had nowhere to keep the confirmed invitation text, and the owner
  held no copy of the applicant's signing key.
- Room version 12 adds a nullable `received_invitations.invitationText` with an
  additive `11 → 12` migration. A row written before v12 has no text, so
  `InvitationClaimIssuanceService` answers `InvitationTextMissing` instead of
  inventing one.
- `FMRC1.` now carries the applicant's P-256 signing public key next to the
  invitation text. The key's fingerprint must equal the claimed device key ID,
  that ID must equal the pending request's device key ID, and the signature
  covers every field, so the owner verifies a claim from its own pending
  request without holding the applicant's key beforehand. A caller can still pin
  the key it learned out of band.
- `InvitationClaimIssuanceService` builds the claim from the stored confirmed
  record: it decodes and self-verifies the stored text, requires the text to
  match the record field by field, and requires the invitation to be inside its
  window.
- The invitations screen takes the applicant's own `FMER1.` code, refuses a code
  whose key is another device's, issues `FMRC1.` for a confirmed received
  invitation, and copies it. The home screen accepts a pasted `FMRC1.` and runs
  the owner-side acceptance service against its pending requests.
- Tests: claim issuance (issued, unconfirmed invitation, mismatched record,
  missing text, expired window, empty request ID, unreadable store), the claim
  format (embedded key bound to the device key ID, swapped key refused, pinned
  key refused, round trip), the received-invitation text round trip, and the
  migration test from versions `1..12` including a v10/v11 row that arrives
  without text.
- Verification status: this increment is pending; the previous claims
  (`8579576`, `a0f58e9`) passed `verify`.
- Still missing: an invitation reference inside the owner decision, removal
  propagation, chain rotation after removal, recovery, a Wi-Fi Direct
  transport, and any device or emulator run of the BLE and Compose paths.



## Removal propagated to the remaining devices — 2026-12-10

- ADR 0027: the pinned initial owner signs one `FMRM1.` removal notice and
  seals it separately to every remaining authenticated device, following the
  same "artifact carries its key" pattern as `FMIV1.` and `FMRC1.`.
- `MessageContentType.REMOVAL` is appended after `MESSAGE` and `RECEIPT`
  because the envelope serializes the ordinal, so the existing content types
  keep their numbers. The notice is the plaintext of a normal sealed envelope
  sealed through the pairwise ratchet chain, so only a family peer that holds
  that key can read it and the removed device receives nothing.
- `MessageReceiveService` returns `RemovalNoticeReceived(noticeText)` and stores
  nothing for that content type.
- `RemovalNoticeAcceptanceService` accepts a notice only when this device pinned
  an initial owner for that family, the notice verifies, its owner device key ID
  and embedded key equal the pinned owner, and it is inside its window; it then
  runs the same authorized local removal and treats an unknown device as
  `AlreadyRemoved`, so a replay changes nothing.
- The chat screen propagates after a successful local removal and applies an
  arriving notice, reporting each outcome.
- Tests: the notice envelope (signature, embedded-key binding, swapped key,
  changed target, window, owner-as-target, round trip, malformed text) and the
  acceptance service (applied, repeated, another signer, unknown family,
  expired, tampered, pinned-key mismatch).
- Not implemented, and not claimed: no removal ledger, no delivery guarantee,
  no key or chain rotation after a removal, no self-leave flow. A device that
  misses the notice keeps its old records.
- Verification status: pending; the run for `c22cd3c` failed on an app compile
  error and on the v12 migration test's missing-table guard, both addressed
  here. CI now annotates compiler and test failures, because the log needs a
  signed-in session.



## Local self-leave — 2026-12-10

- ADR 0028: a device can now leave a family itself, after the user types the
  family's name to confirm, instead of keeping the family, its members, and its
  message history forever.
- `FamilyLeaveService` deletes the family row, which cascades to this device's
  members, devices, pending requests, decisions, owner trust, invitations,
  conversations, messages, peer keys, and chains.
- Two records have no foreign key to the family and are dropped explicitly:
  the initial-owner pin (`InitialOwnerPinRepository.deleteTrustedOwner`) and the
  received invitations that name that family.
- A partial cleanup is reported as `Left(familySpaceId, fullyCleanedUp = false)`
  rather than as a total failure, because the departure itself happened.
- No schema change and no migration: one DAO query, two repository methods,
  one service, one test file, and one section in the chat screen.
- `FamilyLeaveServiceTest` covers a full leave, a mismatched name, an unknown
  family, a partial cleanup, and a refused deletion.
- Not implemented and not claimed: telling the other devices, deleting data
  they hold, or ownership transfer. A removal notice from the owner is still
  the only path that reaches other devices.
- Verification status: `d715a38` passed `verify` (unit tests, debug APK, Room
  schema snapshot); this increment is pending.



## Owner-issued decision ledger — 2026-12-10

- ADR 0029 accepts the ledger part of ADR 0008 and ADR 0013: the owner device
  now records the exact `FMOD1` it signed instead of showing it from transient
  UI state.
- Room v13 adds `owner_issued_decisions`, keyed by family and request, with the
  exact decision text, the outcome, the applicant and owner device key IDs, the
  decision time, and the local recording time, cascading from the family. The
  applicant-side `enrollment_decisions` table is unchanged.
- `OwnerDecisionDao.recordIssuedDecision` is one transaction: the same artifact
  is `ALREADY_RECORDED`, a different artifact on the same request is
  `CONFLICT`, and a conflict never overwrites the first row.
- `OwnerDecisionIssuanceService` returns an existing artifact as
  `AlreadyIssued` instead of signing a second statement, so a recorded
  rejection is never replaced by an approval; a storage failure is
  `Unavailable`, never a success.
- The home screen's Approve and Reject actions issue through the service, so
  every code it shows was recorded first.
- Tests: the ledger DAO (first artifact, idempotent repeat, conflict, cascade,
  unknown request), the issuance service (issued, replay, non-owner, window,
  blank time, storage failure), and the migration test now covers versions
  `1..13` with the new table and its indices.
- Not implemented: the inbox states derived from these records, the ledger
  match at `FMJA1` finalization, the open expiry policy (ADR 0006), and an
  invitation reference inside the decision.
- Verification status: pending.



## Finalization requires the owner ledger match — 2026-12-10

- `EnrollmentFinalizationService` now takes the owner ledger as a required
  dependency and, after both signatures verify, compares the exact decision
  text inside the acceptance with the artifact this owner device recorded.
- No record is `OwnerDecisionNotRecorded` and a different artifact is
  `OwnerDecisionMismatch`; neither creates membership. A matching artifact
  finalizes as before, and an exact replay still reports `AlreadyFinalized`.
- The home screen reports both refusals.
- Tests: the existing finalization cases now run against a ledger holding the
  exact decision text, plus two fail-closed cases.
- Not implemented: derived inbox states and the expiry policy (ADR 0006).
- Verification status: the `db89701` run failed on two inverted assertions in
  `FamilyLeaveServiceTest`, which are fixed here; this increment is pending.



## Owner inbox states derived from the ledger — 2026-12-10

- `OwnerInboxService` derives `PENDING_REVIEW`,
  `APPROVED_WAITING_ACCEPTANCE`, or `REJECTED` for each pending request from
  the owner ledger, and returns the recorded artifact so it can be re-sent.
- The state is derived, never stored: the ledger remains the only record of
  what this device issued, and a finalized request leaves the pending list, so
  `FINALIZED` is not a state of this view. `EXPIRED` stays undecided (ADR 0006).
- The home screen shows each request's state and disables the decision actions
  for a rejected request.
- `OwnerInboxServiceTest` covers the three states and an unreadable ledger.
- Verification status: pending, together with the finalization ledger check.



## Wi-Fi Direct transport — 2026-12-10

- ADR 0030: the second serverless link now has a transport. The BLE-only link
  frame became a shared `MeshLinkCodec`/`MeshLinkFrame` with the same bytes,
  and `LinkFrameStream` adds the length-prefixed framing a byte stream needs.
- `WifiDirectMeshTransport` joins one Wi-Fi Direct group, listens on port 8988
  as the group owner, connects as a member, and announces the sender's device
  key ID in one reserved hello frame, so a link is bound to a device key ID
  rather than to a MAC address or a group role.
- `MeshRuntime` takes a `MeshRadio` on first start and keeps one radio at a
  time; the chat screen offers Bluetooth LE and Wi-Fi Direct and requests
  `NEARBY_WIFI_DEVICES` on API 33+ or `ACCESS_FINE_LOCATION` below it.
- The manifest adds both Wi-Fi permissions with their bounds and marks Wi-Fi
  Direct as optional hardware.
- Unit tested: the shared link codec (renamed cases) and the stream framing
  (two frames back to back, a clean end of stream, a half frame, an oversized
  length).
- Not tested: the transport itself. Group formation, group-owner sockets, and
  the hello handshake have never run on a device or an emulator, so this
  transport is IMPLEMENTED_UNVERIFIED exactly like the BLE one.
- Verification status: pending.



## Gradle Wrapper — 2026-12-10

- The wrapper is now in the repository (`gradlew`, `gradlew.bat`,
  `gradle/wrapper/gradle-wrapper.jar`, and `gradle-wrapper.properties`), and it
  pins Gradle 8.13, so a machine no longer has to install one itself.
- The wrapper files were downloaded without the executable bit, so the CI job runs
  them through `bash ./gradlew`; the README says the same for local builds.
- `Android CI` no longer installs Gradle: `gradle/actions/setup-gradle` reads the
  wrapper, and the three Gradle steps use it. The manual historical-schema
  workflow still installs Gradle 8.13 because it checks out older commits that
  do not contain the wrapper.
- Verification status: pending; this run is the wrapper's first build.



## Recovery is the documented composition — 2026-12-10

- ADR 0031 closes the recovery item without inventing a mechanism: recovery is
  the owner running three existing flows in order — remove the lost installation
  and optionally propagate that removal, invite the replacement installation and
  confirm its fingerprint, then check the claim and issue and finalize the
  decision against the recorded artifact.
- Each step already fails closed on its own, so a wrong order is refused by the
  flow that is out of order.
- Not available and not claimed: key escrow, old-message recovery, message-history
  transfer, ownership transfer, and key rotation. Until a removal notice reaches
  every device, the lost installation still resolves where the notice did not
  arrive.
- Verification status: documentation only; the flows it names are the tested ones.



## Localization through resources — 2026-12-10

- The invitations and chat screens read all of their text from
  `values/strings.xml` (Persian, the default) and `values-en/strings.xml`
  (English), with format arguments for counts, roles, and fingerprints.
- The screens use `stringResource` in layout and `context.getString` inside
  coroutines, because those bodies are not composable contexts.
- The setup screen still holds Persian literals inline; it is the last screen to
  move, and it has no English text yet.
- Verification: the feature commits `6129941` and `21c64f0` passed `verify`
  (unit tests, debug APK, Room snapshot). One run failed first on
  `stringResource` inside `mutableStateOf`, which the next commit fixed.
