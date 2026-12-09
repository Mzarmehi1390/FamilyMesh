# FamilyMesh Handover

Last synchronized: 2026-11-04
Repository: https://github.com/Mzarmehi1390/FamilyMesh
Default branch: `main`

## Last verified repository state

- Branch: `main`
- Latest documentation commit: `7112f0ae2bfbb36a37e186b3a9eb4775d3e81213`
- Latest verified source/CI baseline: `f2b2988b0a4ffd83784cd3f87b2f2c0fd2a0e082` (Android CI #176); current HEAD is `7112f0ae2bfbb36a37e186b3a9eb4775d3e81213` after documentation-only updates
- Latest full successful CI: [Android CI #41828148184](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41828148184); run #177 verify passed but instrumentation retry failed before Gradle execution
- CI result: completed successfully; unit tests, debug APK assembly, and artifact upload all passed.
- Branch protection: disabled; no open issues or pull requests were present at the prior synchronization.

## Product and architecture invariants

- Native Android only: Kotlin, Jetpack Compose, Gradle Kotlin DSL.
- Preserve modular architecture: `app`, `core:common`, `core:storage`,
  `core:designsystem`, `core:identity`.
- FamilyMesh remains private, decentralized, and end-to-end encrypted by
  design. Do not replace P2P with a centralized messaging backend.
- Message content encryption exists as a library layer (ADR 0015). It is not
  wired to a UI, a message store, or a radio transport. Never claim BLE,
  Wi-Fi Direct, relay, cross-device synchronization, revocation, recovery,
  forward secrecy, or production membership authorization exists.
- Keep pairwise conversation keys scoped to one family and two device
  identities. Do not introduce a shared family-wise content key.
- Keep all authorization fail-closed until a reviewed trusted membership
  resolver exists.
- Do not silently replace a lost/invalidated device key.

## Completed implementation visible at the latest verified source commit

- Native Android foundation, Compose UI, Koin dependency injection.
- Room family-space and local member metadata persistence; Preferences
  DataStore.
- Android Keystore P-256 ECDSA signing identity and typed lifecycle policy.
- Signed device-enrollment request with nonce and expiry.
- Bounded manual enrollment proof text codec and local nonce replay storage.
- Local initial-owner bootstrap and signed trust bundle.
- Recipient-side owner fingerprint confirmation and immutable local pin.
- Signed owner decision (`FMOD1.`) verified against the pinned owner and
  exact pending request; persisted atomically.
- Applicant-signed acceptance (`FMJA1.`) bound to the exact approved decision.
- Owner-side verification of both signatures and local pending request.
- Room v7 authenticated-device record insertion and pending-request consumption
  in one transaction.
- Home screen lists authenticated devices for the selected family.
- Decision acceptance service resolves the owner key from
  `InitialOwnerPinRepository` internally; UI callers cannot inject an
  arbitrary owner trust record.
- All four enrollment transfer codecs reject non-canonical/padded Base64URL aliases.
- All enrollment signature verification boundaries reject non-P-256 EC public keys.
- Unit tests cover domain, identity, and local persistence behavior.

## Latest code changes and verification

- Commits: `918b03b` (canonical Base64URL), `36e2d27` (P-256 enforcement), `21dd7ca` (parser cleanup).
- CI #41671671596 and #41671944679 passed their respective security-hardening changes.
- CI #41671995919 passed unit tests, APK assembly, and artifact upload for the latest source commit.
- CI #41672460808 completed successfully for the earlier documentation baseline. Later docs commits through ADR 0005 have no status entries exposed by the available status/PR-run queries; CI is unconfirmed.

## Current work package

**WP — Identity and trusted enrollment protocol review.**

The local enrollment prototype is implemented, but its custom binary payloads
are not the proposed interoperable COSE protocol. ADR 0003 records a
draft v2 profile; primitive KAT 0001 now provides a reproducible signature/encoding fixture.
It remains a proposal: no protocol migration or authorization integration
should be implemented until independent vectors and platform tests validate it.

## Open blockers and risks

1. ADR 0001 remains proposed: code uses JCA P-256 / SHA256withECDSA and
   X.509 public-key bytes with custom domain-separated length-prefixed
   payloads; COSE ESP256 serialization/conversion is not implemented.
2. Nonce consumption is local to one Room database; it is not distributed
   replay protection.
3. Initial-owner trust pinning is a manual out-of-band fingerprint ceremony;
   ownership transfer and multi-owner semantics are undefined.
4. No production `TrustedFamilyMembershipResolver` exists;
   `DenyAllFamilyMembershipResolver` remains the default.
5. No device revocation, recovery, cross-device synchronization, network
   transport, BLE, Wi-Fi Direct, internet P2P, relay, or E2EE messaging.
6. Keystore behavior has not been verified by Android API 31+ instrumentation
   tests on physical/emulated devices.
7. Room migrations and transaction behavior need Android instrumentation
   coverage.
8. Gradle Wrapper is absent. CI currently installs Gradle 8.13 and JDK 17.
9. Original Master Engineering Prompt was not present among the accessible
   repository/project files during this synchronization. Do not invent its
   contents; use the repository roadmap and established project invariants.

## Next exact engineering action

Review ADR 0003's COSE v2 profile and produce cross-language known-answer
vectors for the key representation, protected headers, external AAD,
Sig_structure, and ECDSA DER/R||S conversion. Then add parser and malformed
input tests before any migration implementation. Keep networking and
authorization integration blocked until replay scope, trust lifecycle,
revocation, and recovery are also resolved.


## Latest lifecycle audit (documentation proposal)

- ADR 0007 traces the separate applicant and owner Room stores through FMER1,
  FMOD1, and FMJA1. Applicant-side decision import deleting its local pending
  row does not remove the owner's independent request row.
- A concrete owner-inbox gap remains: creating FMOD1 does not persist an
  owner-side decision or update inbox status. Rejected requests remain
  labelled as awaiting review; approved requests remain indistinguishable
  until the owner receives FMJA1 and finalizes.
- Pending-request expiry cleanup is still absent. Do not delete owner pending
  rows on approval issuance until a reviewed design preserves the request
  facts required by FMJA1 verification.
- ADR 0007 is an audit/design proposal only. No runtime or schema change was
  made. Required next work: decide owner-side lifecycle states, then implement
  cross-device state tests and Room instrumentation tests.


## 2026-11-03 — Room and expiry review handover

- ADR 0009 records the current Room v7 migration chain and the fact that
  current CI does not run Android instrumentation tests. It defines the
  migration and transaction test acceptance criteria for a future owner
  decision ledger; it does not change schema or runtime.
- ADR 0006 now compares receipt-deadline and signed-event-deadline expiry
  policies. No policy or numeric TTL/skew value has been selected.
- Before implementing owner-ledger persistence, obtain product/security
  answers to the offline-delivery, expiry-purpose, delivery-delay,
  clock-rollback, and retention questions in ADR 0006.
- Keep schema changes additive, preserve applicant-side
  `enrollment_decisions` semantics, and require exact owner-issued FMOD1
  matching before FMJA1 finalization.
- CI #41678430461 (ADR 0009) and #41678451624 (Work Log) passed. Verify CI
  independently for the later ADR 0006 clarification commit.


## 2026-11-03 — Enrollment clock trust-boundary handover

- ADR 0010 traces `nowEpochMillis` through proof receipt, decision import, and owner finalization services to the Compose call sites. Current UI supplies `System.currentTimeMillis().coerceAtLeast(0L)`; services do not independently authenticate or acquire time.
- Treat this as a mutable wall-clock/caller-boundary limitation, not proof that current UI accepts arbitrary timestamp text. A clock abstraction alone is not a security-grade anti-rollback source.
- Keep signed event timestamps separate from local receipt/recording timestamps.
- Do not change expiry/finalization behavior or add cleanup until ADR 0006's policy and threat model are accepted. Then review ADR 0008/0009 before implementing owner ledger/schema work.
- ADR 0006 clarification CI #41680089589 and Work Log CI #41680127933 passed. ADR 0010: `0d7271217f308d7f854555bc7b5871b5628550a8`.


## 2026-11-03 — Finalization replay audit handover

- ADR 0011 records that the current owner-side already-finalized path compares applicant key ID and signature bytes before validating the complete FMJA1 artifact. This can report a changed envelope as an already-finalized replay if those two values are retained.
- Existing membership rows lack an exact FMJA1 artifact or complete-payload digest, so do not claim exact replay for legacy records without an explicit compatibility policy.
- A future additive replay-identity field must be persisted atomically with membership finalization and covered by Room migration, legacy-row, restart, and concurrency tests. Coordinate with ADR 0008/0009.
- No runtime/schema change was made. ADR 0011 commit: `ede1f826b2a612e32173dc8050b34f7ea6766770`; CI pending.


## 2026-11-03 — Unified Room v7-to-v8 persistence handover

- ADR 0012 proposes one additive Room 7 → 8 migration containing both the ADR 0008 owner-issued decision ledger and exact FMJA1 replay digest. Do not create two competing migrations from v7.
- Digest input is a versioned domain separator ending in NUL plus UTF-8 of `EnrollmentAcceptanceTextCodec.encode(decodedAcceptance)`. The canonical codec includes nested FMOD1 and all acceptance fields. Digest is an idempotency identifier, never a replacement for first-time signature/trust verification.
- v7 authenticated-device rows migrate with NULL digest. Their original FMJA1 artifact is not recoverable from stored columns; exact-replay success must not be inferred for these legacy rows.
- ADR 0009 links the unified migration and includes replay identity coverage. No runtime or schema code changed.
- Before implementation: approve ADR 0008 ledger semantics; review ADR 0012; keep ADR 0006 expiry decisions separate; add emulator/Room migration coverage as required by ADR 0009.
- ADR 0012: `cd1b3316fe14c572ae06f5c8ad3f53d29cd45212`; ADR 0009 update: `c086128f9f1ee2f0f98197f34d20b1edc375e19d`. CI pending.


## 2026-11-03 — Owner decision issuance consistency handover

- ADR 0013: owner approve/reject actions currently sign FMOD1 into transient Compose state; they do not persist the issued decision. The owner can sign opposite outcomes for the same pending request.
- Applicant-side import deletes only the applicant-local pending row. It does not update the owner installation.
- Owner finalization validates the nested FMOD1 signature/request binding but does not compare it with a durable owner-issued artifact. Therefore an earlier signed approval may still finalize after a later rejection was also issued, while the owner pending row remains.
- Required invariant: persist one authoritative exact FMOD1 per family/request; exact reissue returns stored text; a different artifact/outcome conflicts; finalization requires exact match to the stored approval. Do not solve with a UI-only flag or by deleting request facts.
- This is distinct from FMJA1 replay identity in ADR 0011/0012. Coordinate both in the single v7 → v8 migration proposal. Keep ADR 0006 expiry decisions separate.
- No runtime/schema/protocol/crypto/transport changes. ADR 0013: `99df7d830ca6cad0d3c54723de7c262041160b6d`; CI pending.


## 2026-11-03 — Enrollment persistence test-coverage handover

- ADR 0014 audits the actual validation boundary: current CI runs unit tests and debug APK assembly, not instrumentation or Room migration tests.
- `:core:storage` currently has no test/androidTest source sets or test dependencies; Room schema export is disabled.
- The enrollment identity service tests use fake repositories. Do not treat them as evidence for SQLite transaction rollback, concurrent uniqueness, foreign-key behavior, migrations, or database reopen durability.
- ADR 0014 defines the required sequence: add Room DAO tests, build historical schema fixtures for versions 1–7, test migrations/constraints, then run emulator instrumentation as a separate CI check.
- Five CI runs for ADR 0013 and its coordinated documentation updates succeeded (#41689232031, #41689300728, #41689312246, #41689319946, #41689327795).
- ADR 0014 is documentation-only. No runtime, schema, CI, protocol, crypto, or transport changes were made. Before implementing owner-issued persistence, review ADR 0008/0012 and resolve ADR 0006 expiry policy.


- Follow-up: ADR 0014 records a potential same-artifact import race. Sequential replay ignores local `recordedAtEpochMillis`, but the DAO's concurrent existing-row equality includes it; test same signed FMOD1 arriving concurrently with different local receipt times before deciding whether that race should be idempotent or conflict.


## 2026-11-03 — Room DAO instrumentation baseline handover

- `:core:storage` now has an Android instrumentation runner and an initial Room/SQLite test class covering nonce replay rejection, applicant decision persistence/replay/conflict, and owner finalization/replay/conflict.
- CI has a separate emulator-backed `storage-instrumentation` job invoking `gradle :core:storage:connectedDebugAndroidTest`; reports are uploaded even on failure.
- This does not yet satisfy all ADR 0009/0014 acceptance criteria. Still required: real historical schema fixtures for versions 1–7, injected rollback failures, concurrent import/issuance cases, and database close/reopen durability.
- Initial commits: `3b38a2a1` (storage test configuration), `e94f00e9` (CI), `5868c4a0` (DAO tests). Verify the first emulator CI results before extending the suite.
- No production runtime, schema, protocol, cryptographic, or transport changes.


- The instrumentation suite was expanded after the baseline: it now checks rollback of nonce insertion when pending insertion fails and verifies pending/nonce state after closing and reopening a file-backed database. Verify the latest emulator run before treating these cases as validated.


## 2026-11-04 — Historical Room schema artifacts inspected

- Downloaded and parsed all seven v1–v7 schema JSON artifacts from workflow run #41864521401. Full inventory, identity hashes, entity progression, indices, FKs, and limitations are in `docs/architecture/room-historical-schema-audit.md`.
- Exported schema shapes align with the source migration chain. This is not yet a MigrationTestHelper or SQLite upgrade pass; no row-preservation result is claimed.
- Current Room version remains 7. No v8 schema/runtime change was made.
- Latest repository HEAD: `7112f0ae2bfbb36a37e186b3a9eb4775d3e81213`.
- Next exact action: confirm all seven workflow job conclusions, add the authentic schema fixtures under the Room schema directory, implement MigrationTestHelper coverage for starting versions 1–7, then execute on API 34 and inspect JUnit XML.



## 2026-12-09 — Messaging foundation handover (ADR 0015)

- The project owner accepted ADR 0015 and instructed the implementation to
  proceed with pairwise E2EE messaging and transport framing. Only those
  gates are reopened; enrollment persistence gates (ADR 0008/0012) and the
  expiry-policy decisions in ADR 0006 remain open.
- Implemented: `:core:crypto` (agreement-key boundary and fingerprint,
  signed agreement-key binding, HKDF-SHA-256, conversation-key derivation,
  AES-256-GCM cipher, `FMM1.` envelope, sealing suite); `:core:transport`
  (frame codec, fragmentation, reassembly, `MeshTransport`, loopback
  transport); `:core:common` messaging contracts.
- The agreement key is a separate P-256 EC key with `PURPOSE_AGREE_KEY` and
  is never the signing key. Its ID is a domain-separated SHA-256 fingerprint
  over the X.509 SPKI bytes.
- Replay protection is a per-sender message ID plus a five-minute future and
  thirty-day age acceptance window; it is local only. A replayed envelope
  still decrypts, which is why the ratchet and a durable replay record are
  next.
- Do not write conversation keys, plaintext, or nonces to logs, the
  clipboard, or crash reports.
- Before shipping: implement the BLE and Wi-Fi Direct transports, add Room
  conversation/message tables with a migration and message dedupe, wire the
  modules into Koin and the chat UI, run Android instrumentation for
  Keystore ECDH, and threat-model the full message path.
- Verification status: no CI run has executed for this increment. Run
  `gradle testDebugUnitTest` and `gradle assembleDebug` before recording it
  as verified.



## 2026-12-09 — Message store and pipeline handover (ADR 0016)

- Room is now version 8. The additive `7 → 8` migration adds
  `conversations`, `chat_messages`, and `peer_agreement_keys`. ADR 0016
  supersedes only the version number reserved by ADR 0012; the owner decision
  ledger and exact-FMJA1 replay digest move to a later version and keep their
  approval gate.
- `MessagingDao` and the Room repositories implement pairwise conversations,
  message dedupe by sealed message ID, delivery states, and one verified
  agreement key per peer. Do not let a second agreement key overwrite the
  first; replacement needs a reviewed rotation flow.
- `MessageSendService` persists `QUEUED` before offering bytes and treats
  `SENT` as transport acceptance only. `MessageReceiveService` refuses
  malformed envelopes, other families, a transport-peer mismatch, a wrong
  recipient, a send time outside the window, a replayed message ID, an
  unknown peer, and failed authentication, in that order.
- `MeshTransport.observeInbound` now promises one complete payload per
  transfer; the loopback transport reassembles frames internally.
- Koin now registers the agreement-key manager, binding issuer, cipher suite,
  messaging repositories, and agreement-key acceptance service. Send/receive
  services are not registered until a real `MeshTransport` exists.
- Not implemented: chat UI, BLE or Wi-Fi Direct transport, retry worker,
  membership resolver, invitations, removal, revocation, recovery, ratchet.
- Verification status: no CI run and no emulator run for these commits. Run
  `gradle testDebugUnitTest`, `gradle assembleDebug`, and
  `gradle :core:storage:connectedDebugAndroidTest` before claiming any
  result. The new v8 schema fixture is generated by KSP in CI.


## 2026-12-09 — BLE transport handover (ADR 0017)

- `BleMeshTransport` implements `MeshTransport` over one GATT service with a
  readable identity characteristic and a writable inbound characteristic.
  Peers are tied to device key IDs read over GATT, never to Bluetooth
  addresses.
- `BleLinkCodec` carries the claimed sender identity with each chunk. That
  claim is untrusted; never treat it as authentication. The receive pipeline
  compares it with the envelope sender.
- Bluetooth permissions are declared in the app manifest
  (`BLUETOOTH_SCAN` with `neverForLocation`, `BLUETOOTH_ADVERTISE`,
  `BLUETOOTH_CONNECT`). The caller must request them at runtime; without
  them `start()` reports `FAILED` and never crashes.
- `AgreementKeyBindingTextCodec` (`FMAB1.`) is the out-of-band exchange for
  the peer agreement key. Verification against the authenticated-device
  signing key is still mandatory; the text is not encrypted.
- BLE is IMPLEMENTED_UNVERIFIED. GATT discovery ordering, MTU limits, write
  timeouts, and permission prompts must be tested between two real devices
  before this link is called working.
- Still missing: Wi-Fi Direct link, chat UI, retry worker, membership
  resolver, invitations, removal, revocation, recovery, ratchet.


## 2026-12-09 — Chat screen and mesh runtime handover

- `FamilyMeshApp` is the activity root now: the setup/enrollment screen is the
  default view and a single button opens the chat screen. Do not remove the
  setup screen from the graph; enrollment still happens there.
- `MeshRuntime` owns the one `BleMeshTransport` and builds the send/receive
  services over it. The transport cannot be created before the device identity
  exists, which is why it is not a plain Koin transport binding.
- `FamilyMeshMessagingScreen` requests the Bluetooth permissions itself and
  reports radio state. It shares `FMAB1.` bindings and imports a peer binding
  only after verifying it against the peer's authenticated-device signing key.
- Never treat a stored peer agreement key, a displayed conversation, or a
  `SENT` label as membership, authorization, or delivery confirmation.
- Verification status: nothing has run. The UI, the permission flow, and the
  BLE path all need emulator and two-device testing.
- Next exact action: request permissions through a shared UI state, add a
  queued-message retry worker, then run the whole path on an emulator and
  between two devices before adding Wi-Fi Direct.
- Still missing: Wi-Fi Direct link, retry worker, delivery-status surface,
  membership resolver, invitations, removal, revocation, recovery, ratchet.


## 2026-12-09 — Queued flush and device-local resolver handover

- `MessageDeliveryService.flush` re-seals each queued message with its
  existing message ID, so the receiver's dedupe still matches, and keeps the
  original send time. It stops at the first message the transport cannot
  accept. Trigger it from the chat screen; there is no background worker.
- `LocalAuthenticatedMembershipResolver` (ADR 0018) resolves the pinned owner
  as `OWNER` and a finalized authenticated device to its recorded role.
  Everything else returns `null`. It is registered with the authorization
  service, but no UI action authorizes through it yet.
- This resolver is a device-local view. Never present it as globally current
  membership, and do not use it to claim removal, revocation, or recovery.
  A corrupt role string, a blank identifier, and another family all fail
  closed.
- Verification status: the first CI run for the messaging foundation failed
  at `:core:transport:compileDebugKotlin` because the BLE scanner and
  advertiser imports pointed at `android.bluetooth` instead of
  `android.bluetooth.le`. That is fixed. The rerun and the instrumentation
  job results are still pending.
- Next exact action: read the rerun result, fix anything it reports, then add
  the Wi-Fi Direct link and the invitation/removal flows that use the
  resolver.


## 2026-12-09 — Invitation lifecycle handover

- ADR 0019 accepts the invitation domain. `FamilyInvitation` is a bearer
  offer bound to one family and one proposed role; it is never membership and
  never a role grant.
- `InvitationLifecyclePolicy` computes expiry from the caller's clock at use
  time (no timers), allows exactly one redemption, refuses expired or revoked
  invitations with typed exceptions, and rejects an inconsistent record at
  construction.
- `InvitationRepository` is a persistence contract only. Before redeeming on
  an inviter's behalf, resolve the inviter through
  `FamilyAuthorizationService`; redemption is not authorization.
- Not implemented: Room persistence (schema v9), invitation text encoding,
  redemption UI, and the link from a redeemed invitation to an enrollment
  request.
- Still absent: device removal, revocation propagation, ownership transfer,
  recovery.


## 2026-12-09 — Invitation persistence handover

- Room is now version 9. `family_invitations` is additive over v8 and shares
  no column with the enrollment tables.
- Redemption runs in one transaction: read the row, apply
  `InvitationLifecyclePolicy`, then update only while the state is still
  `PENDING`. Two devices cannot consume one invitation, and an expired row is
  never rewritten.
- An invitation lifetime longer than seven days is refused at creation. Do not
  lengthen that bound without a review decision.
- Never treat a redeemed invitation as membership: it does not create an
  authenticated device and it does not approve enrollment.
- Not implemented: invitation text encoding, redemption UI, and the hand-off
  from a redeemed invitation to an enrollment request.
- Verification status: CI still has not passed `:core:transport`; the earlier
  failure was `startAdvertising` returning nothing, and the transport now
  listens to `AdvertiseCallback.onStartFailure`. The latest run is pending.


## 2026-12-09 — Signed invitation text and screen handover

- ADR 0020 adds `SignedFamilyInvitation`, its signer, verifier, and the
  `FMIV1.` text codec. The inviting device signs the family, role, window,
  and its own device key ID.
- Verify against a signing key from a trusted record only (pinned owner or a
  finalized authenticated device). A verified signature is not authority:
  check `CREATE_INVITATION` through `FamilyAuthorizationService`.
- `FamilyMeshInvitationsScreen` creates and signs a local invitation, copies
  the text, lists invitations with their effective state, and revokes a
  pending one. It states that the text is unencrypted and is a bearer offer.
- Redemption on another device, and the hand-off from a redeemed invitation
  to an enrollment request, are not implemented. Do not claim that redeeming
  an invitation enrolls a device.
- Verification status: the verify job failed on two tests that expected an
  `IllegalArgumentException` where truncation surfaces as an `EOFException`;
  both are fixed. No green result is claimed yet.


## 2026-12-09 — Local device removal handover (ADR 0021)

- `DeviceRemovalService` requires `REVOKE_MEMBER` from the authorization
  service before it changes anything. It protects the pinned owner, refuses
  self-removal, and then removes the device record, the stored peer agreement
  key, and the conversation with its messages.
- Never treat a local removal as distributed revocation. Other installations
  and the removed device learn nothing, and the removed device can still hold
  the old pairwise key. Key rotation after removal is not implemented.
- The chat screen exposes a removal action per authenticated device; the
  outcome is shown as a typed message, not a generic success.
- Verification status: CI `verify` passed for the messaging foundation
  (unit tests, debug APK, Room schema snapshot). The emulator job for the
  newer schema is still running, and the removal increment is not pushed yet.


## 2026-12-09 — Invitation onboarding handover (ADR 0022)

- `FMIV1.` now carries the inviter's signing public key, and the signature
  covers it. The fingerprint of that key must equal the invitation's
  `inviterDeviceKeyId`; `verifySelfConsistent` checks exactly that.
- An invitee has no family records, so `verifySelfConsistent` is all it can
  check alone. A `Accepted` result with `requiresFingerprintConfirmation`
  means the fingerprint has not been compared yet; do not store or act on it
  before the out-of-band comparison.
- `verify` is for callers that already hold a trusted key for that device;
  it still does not prove current membership or authority to invite.
- Parity note: the invitation text is unencrypted and is a bearer offer.
- Not implemented: the received-invitation table (schema v10), the redemption
  screen, and the invitation reference in the enrollment request and owner
  decision.
- Verification status: the `google_apis` emulator never booted, so the job
  now uses an `aosp_atd` image; the first run with it is pending. No green
  result is claimed for this increment.


## 2026-12-09 — Room tests now run on the JVM (ADR 0023)

- The five storage tests live in `core/storage/src/test` and use
  `RobolectricTestRunner` at API 34. The emulator job is gone from
  `android-ci.yml`; a device run happens only when someone asks for one.
- `MigrationTestHelper` reads the exported schema directory from the test
  assets. Do not disable `unitTests.isIncludeAndroidResources`; Robolectric
  needs it, and the schema fixtures disappear without the asset directory.
- A passing `verify` now means the migrations from versions `1..9`, the DAO
  constraints, cascades, transactions, and the invitation expiry rules
  actually executed. It does not mean anything ran on a phone.
- Still device-only: Keystore signing and ECDH, BLE between two phones, the
  UI, and the Compose permission flow.
- Next exact action: read the first Robolectric result, then add the
  received-invitation table (schema v10) with its migration test and the
  redemption screen.


## 2026-12-09 — Sealed delivery receipts handover (ADR 0024)

- The `FMM1.` header now carries a content type inside the authenticated
  header. Do not add a content type outside the header, and do not let a
  caller pick a type at open time: `openContent` reports the authenticated
  type from the envelope.
- A receipt is a second sealed envelope. `DELIVERED` now means the peer
  stored the message; it still does not mean a person read it, and there is
  no read state.
- A receipt for an unknown message, another family, or a message this device
  did not send is refused. Receipts are not stored, so a replay is a no-op
  rather than a duplicate.
- Everything else stays as it was: static pairwise key, no ratchet, no
  cross-device delivery synchronization, and no relay.
- Verification status: `verify` passed on `a137fb5` (all unit tests, the
  debug APK, and migrations `1..10` on the JVM). The receipt increment is
  pushed and its run is pending.


## 2026-12-09 — Ratchet chains persisted and used

- Room version 11 adds `conversation_chains`, keyed by family, peer, and
  direction, with a cascade from the family. Do not store one row per
  conversation: the send and receive directions are separate chains and must
  stay separate.
- `ConversationRatchetService` seeds a chain from the pairwise key only when
  no row exists, seals with the chain message key at the chain counter, and
  rewrites the chain afterwards. Opening advances to the envelope counter and
  rewrites the chain.
- A message behind the chain is refused with `MessageKeyDiscarded`, and a
  missing or unreadable chain fails with `StateUnavailable`. Never add a
  fallback to the static key; a silent downgrade would remove the
  guarantee.
- The counter is inside the authenticated `FMM1.` header and associated
  data, so a rewritten counter fails decryption.
- Not wired: the send, receive, and receipt services still use the static
  conversation key. Runtime forward secrecy is not claimed.
- Verification status: the ratchet increment is pushed and its run is
  pending; `verify` passed on `0c0ccaa`'s predecessor checks.


## 2026-12-09 — Ratchet wired into the services

- `MessageSendService`, `MessageReceiveService`, and `MessageReceiptService`
  take an optional `ConversationRatchetService`. With one, they seal and open
  through the chains; without one, they use the static conversation key, so
  the older unit tests still describe the static path.
- `MeshRuntime` passes the ratchet to all three, so the app runs on chains.
  Do not add a fallback that silently drops to the static key on a ratchet
  error: a discarded key is a typed result and a state error is
  `KeyUnavailable`.
- A receipt travels on the receiver's send chain back to the sender, because
  each direction has its own chain.
- Still absent: post-compromise recovery (no Diffie-Hellman ratchet), chain
  rotation on device removal, and recovery.
- Verification status: the first ratchet run failed on two crypto tests whose
  expectation assumed a message key comes from the counter-zero chain; they
  now advance the chain. The current run is pending.
