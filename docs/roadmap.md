# Roadmap

## Milestone 0 — Project Foundation

- [x] Android project skeleton and module boundaries
- [x] Kotlin and Jetpack Compose setup
- [x] Android 12 minimum platform policy (API 31)
- [x] Dependency injection bootstrap
- [x] Preferences DataStore foundation
- [x] Room runtime and compiler foundation
- [x] Basic launch screen and shared theme
- [x] Unit-test baseline
- [x] GitHub Actions workflow
- [x] Verify unit tests and debug APK on the clean GitHub Actions Ubuntu/JDK 17/Gradle 8.13 environment (latest verified run: 2026-11-03)
- [x] Add and validate the Gradle Wrapper (pins Gradle 8.13 in CI)

## Milestone 1 — Domain and identity

- [x] Define immutable family-space and member domain models
- [x] Define repository contract for observing family spaces and members
- [x] Implement device-local Room persistence for family spaces
- [x] Add local member-list persistence (metadata only; not authenticated enrollment)
- [x] Document proposed invitation and membership lifecycle
- [x] Document device identity, initial trust, key lifecycle, and recovery requirements
- [x] Add protocol-neutral device identity model and key-manager boundary
- [x] Define explicit read-versus-create identity operations and typed lifecycle failures
- [x] Document reinstall and missing-key recovery constraints
- [x] Add pure identity-artifact reconciliation policy and unit tests
- [x] Add protocol-neutral enrollment-request lifecycle model and unit tests
- [x] Define proposed role-permission matrix and pure policy unit tests
- [x] Add explicit domain authorization decisions and typed policy-denial result
- [x] Define authorization-service boundary that resolves membership by device identity (contract and tests only)
- [x] Add fail-closed default membership resolver and tests
- [x] Add a device-local resolver from the pinned owner and finalized devices (ADR 0018)
- [ ] Propagate membership changes across devices before treating the resolver as authoritative
- [x] Make authorization fail closed on resolver errors and preserve coroutine cancellation
- [x] Record proposed device-authentication signature profile (P-256 ECDSA/SHA-256 with COSE ESP256); implementation review gates remain open
- [x] Add signed device-enrollment request envelope with nonce and expiry binding
- [x] Add public-key signature verification and tamper/expiry tests
- [x] Add durable one-time nonce-store contract and Room implementation with schema migration
- [x] Add fail-closed proof acceptance service and replay tests
- [x] Add bounded, versioned text export/import codec for signed enrollment proofs and public identities
- [x] Persist verified incoming enrollment requests atomically with nonce consumption and expose a local review inbox
- [x] Add explicit, one-per-family local initial-owner bootstrap bound to the current device key
- [x] Add signed, bounded initial-owner trust bundle export/verification primitives (manual out-of-band fingerprint check still required)
- [x] Add explicit recipient-side fingerprint confirmation and immutable local owner-key pinning
- [x] Add signed, bounded owner decision artifacts bound to the exact family, request, applicant key, and pinned owner key (portable statement only; no membership grant)
- [x] Persist verified owner decisions atomically and close the matching pending inbox request (no member creation)
- [x] Record the exact owner-issued decision in a separate ledger (ADR 0029)
- [x] Require the owner ledger match at finalization and derive the inbox states (ADR 0029 follow-ups)
- [x] Add applicant-signed acceptance bound to the exact approved owner decision
- [x] Verify owner and applicant signatures on the owner device before finalization
- [x] Atomically persist an authenticated family-device record and consume the pending request
- [x] Expose authenticated family-device records for the selected family in the home screen
- [ ] Complete protocol review for canonical encoding, key identifiers, signature canonicality, and persistent replay protection
- [x] Implement Android Keystore P-256 signing-key storage and public identity retrieval
- [x] Add explicit local device-identity setup and protection-level status to the home screen
- [x] Document recovery as the composition of removal, re-invitation, and approval (ADR 0031)
- [ ] Add key escrow, ownership transfer, or old-message recovery
- [ ] Define trusted initial-owner ceremony and ownership transfer
- [ ] Define trusted device enrollment, revocation, and recovery
- [x] Add authorized local device removal with message and key cleanup (ADR 0021)
- [x] Propagate a removal notice from the pinned owner to the remaining devices (ADR 0027)
- [ ] Verify a removal notice between two devices over BLE
- [x] Rotate the pairwise key and chains after a removal (ADR 0035: two-phase prepare/commit with `REKEY` announcements; not verified on hardware)
- [x] Add a local self-leave flow that drops the family, its pin, and its accepted invitations (ADR 0028)
- [ ] Tell the other devices when this device leaves
- [x] Implement the invitation domain model and pure lifecycle policy (ADR 0019)
- [x] Persist invitations and encode invitation text
- [x] Add an invitation screen that creates, shares, redeems, and revokes
- [x] Verify a received invitation text against the inviter's trusted key
- [x] Add a redemption screen that stores a verified invitation locally
- [x] Record and implement the onboarding ceremony for a family the invitee has never seen (ADR 0022)
- [x] Carry an applicant's signed invitation claim (`FMRC1.`) with its enrollment request and check it on the owner device (ADR 0026)
- [x] Reference the invitation inside the owner decision and record it in the ledger schema (ADR 0037: Room v16, a signed version-2 `FMOD1.` payload, and a typed mismatch at finalization)
- [ ] Threat-model identity and enrollment before implementing network behavior

## Milestone 2 — Secure messaging foundations

Select and document reviewed cryptographic building blocks, key lifecycle, and message envelope formats before implementation.

- [x] Record messaging crypto and transport decisions in ADR 0015 (owner decision)
- [x] Add a separate P-256 ECDH agreement key with a signed binding to the device signing key
- [x] Add HKDF-SHA-256 conversation-key derivation with RFC 5869 known-answer tests
- [x] Add AES-256-GCM pairwise content encryption with header-bound associated data
- [x] Add the bounded `FMM1.` sealed-message text envelope
- [x] Add sealing/opening suite and tamper, wrong-recipient, and wrong-peer tests
- [x] Add sealed delivery receipts so `DELIVERED` means the peer stored the message (ADR 0024)
- [x] Persist conversations, messages, and verified peer agreement keys in Room v8 (ADR 0016)
- [x] Add send/receive pipeline with time-window, replay, and unknown-peer refusals
- [x] Add a symmetric ratchet with persisted counters and a durable replay record
- [x] Implement the symmetric ratchet core with per-direction chains (ADR 0025)
- [x] Carry the ratchet counter in the envelope and persist chain state (Room v11)
- [x] Carry the ratchet counter in the authenticated envelope and persist both chains (Room v11)
- [x] Switch the send, receive, and receipt services to the ratchet chains
- [x] Switch the send, receive, and receipt services to the ratchet when the runtime provides it
- [ ] Add a Diffie-Hellman ratchet and rotate the chains on device removal
- [x] Rotate the pairwise key on membership change (ADR 0035)
- [x] Add post-compromise recovery: mutual on-demand rotation without re-enrollment (ADR 0036)
- [ ] Add Android instrumentation coverage for Keystore ECDH
- [ ] Threat-model the complete message path before claiming production security

## Milestone 3 — Connectivity and synchronization

Design peer discovery, transport abstraction, offline behavior, revocation propagation, and synchronization. Avoid treating transport security as a replacement for end-to-end encryption.

- [x] Add a bounded transport frame codec with fragmentation and reassembly
- [x] Add the `MeshTransport` contract and a loopback transport for tests
- [x] Implement a BLE transport against the contract (ADR 0017; not yet verified on hardware)
- [x] Implement the Wi-Fi Direct transport against the contract (ADR 0030; not verified on hardware)
- [ ] Verify both radio transports between two devices, including group formation, GATT MTU, and permission flows
- [ ] Add peer discovery (the offline queue, the retry pass, and sealed delivery receipts already exist)

## Milestone 4 — Product experience

Build family spaces, conversations, delivery states, accessibility, and localization.

- [x] Add the conversation list and chat screen over the implemented message store
- [x] Redraw the chat as Telegram-style bubbles with day chips, delivery marks, and a composer
- [x] Adopt the Vazirmatn typeface and a Telegram-like light and dark theme
- [x] Make the device list the home screen, Telegram-style, with the last message of each peer
- [x] Search the chat list by peer key or last message
- [x] Search a chat's messages by their text or an attachment's file name
- [x] Delete one message on this device from its bubble (local only, not a recall)
- [x] Give the setup and invitation screens the same app bar as the chat list
- [x] Add agreement-key sharing and peer-key acceptance to the chat flow
- [x] Add a queued-message flush that re-seals and retries when the peer is reachable
- [x] Retry queued messages in a background pass while the mesh runtime runs
- [x] Show delivery states and an explicit offline/queued indicator
- [x] Add Persian and English localization with right-to-left layout support (Persian is the default in `values/`, English in `values-en/`, `supportsRtl` is declared; the English layout has not been looked at on a device)
- [x] Show the setup screen in Persian with the rest of the app
- [x] Move the invitation screen's text into `values/` and `values-en/` resources
- [x] Move the chat screen's text into the same resources
- [x] Show each message's time and let it be copied
- [x] Stamp each conversation row with the time of its last message
- [x] Move the setup screen's text into the same resources
- [x] Redraw the setup steps as Telegram-style settings list rows, not cards
- [x] Show a peer's display name on its conversation row and in the chat header (ADR 0032: a wire field and Room v14)
- [x] Open the fingerprint verification sheet from the chat header
- [x] Add a PIN app lock with a salted PBKDF2 hash (ADR 0033)
- [x] Re-ask the PIN when the app leaves the foreground
- [x] Add biometric unlock with the PIN kept as fallback (`androidx.biometric`)
- [x] Open the Help and about screen on a fresh install and from the empty chat list
- [x] Draw every icon from Font Awesome 6 Free Solid instead of text glyphs
- [x] Lighten the dark scheme to Telegram's blue-grey palette
- [x] Add a back action from the setup list to the chat list
- [x] Keep the process in the foreground with a connected-device service while the mesh is in use
- [x] Notify a stored message that came from a peer other than the open chat
- [x] Receive in the service itself, so a message arrives with no chat screen open
- [x] Send and receive photos and files as `FMAK1.` records inside the sealed body (ADR 0034; 48 KiB cap, images downscaled)
- [x] Record and play voice notes as `FMAK1.` records (AMR-NB, capped at 30 seconds)
- [x] Add the family group conversation: one sealed envelope per member, a merged view, sender names, and a whole-family retry (fan-out proven on three linked identities)
- [x] Draw the interactive surfaces in neomorphism (bubbles, the action button, the setup panels, the lock gate, the app bar)
- [x] Lead the setup list with a start-here group and keep the manual ceremony under advanced
- [x] Fold the agreement-key and recovery cards under advanced in the peer settings
- [x] Raise every icon control, the invitation buttons, and the peer settings' choice rows to a 48 dp touch target, and review the screen-reader labels (docs/accessibility.md)

## Milestone 5 — Hardening and release

Expand automated tests, threat-model review, privacy review, release signing, and operational documentation.

## Current work package

**WP — Messaging transport, persistence, and chat experience.** ADR 0015 is
accepted and its library layer is implemented and unit tested. The next
increment is a real radio transport, a Room message store, and the chat UI, so
the implemented encryption can carry a message between two devices. Enrollment
protocol gates that do not block messaging remain open and are listed below.

Required gates:
- [x] Review current bounded parsing and reject non-canonical Base64URL aliases across all four transfer envelopes
- [x] Enforce P-256-only public-key parsing at all enrollment signature-verification boundaries
- [x] Record messaging crypto and transport decisions (ADR 0015) and implement them with unit tests
- [ ] Select canonical interoperable COSE_Key / COSE_Sign1 wire representation (deferred by ADR 0015 until a second implementation exists)
- [x] Add first reproducible primitive COSE v2 known-answer vector (one artifact context; not full interoperability approval)
- [ ] Define strict ECDSA-to-COSE signature conversion and low-S policy
- [ ] Finalize versioned public-key serialization and key-ID derivation (current v1 remains SHA-256 over X.509 SPKI with domain separation)
- [ ] Resolve the gap between the proposed COSE ESP256 profile and current JCA ECDSA / X.509 / custom length-prefixed payload implementation
- [ ] Define replay protection and nonce retention across multiple devices (messaging v1 has a local dedupe window only)
- [ ] Define trusted owner ceremony, ownership transfer, revocation, and recovery
- [ ] Threat-model the complete enrollment flow, including local database tampering, clock skew, compromised devices, and offline peers
- [ ] Add Android API 31+ Keystore instrumentation coverage, including ECDH agreement
- [ ] Add Room migration and transactional persistence tests on Android
- [x] Implement a BLE transport and a Wi-Fi Direct transport over one shared link frame (ADR 0017, ADR 0030)
- [ ] Verify a real message exchange between two devices over either transport
- [x] Implement the internet relay client (ADR 0038): `InternetRelayTransport`, `MeshRadio.INTERNET_RELAY`, the endpoint setting, and the route test
- [ ] Deploy the relay server (a stateless WebSocket relay per ADR 0038) and point the endpoint setting at it
- [x] Reduce the membership ceremony to a guided pairing screen: four scans, one join code carrying the request and its claim (`FMJOIN1.`), the owner approving with one tap (same signed artifacts, same verifications)

A draft COSE v2 profile and migration considerations are documented in
ADR 0003. Its proposals are not production decisions until interoperability
vectors, platform tests, and security review are complete.
