# ADR 0015 — Messaging cryptography and mesh transport decisions

- Status: **Accepted by the project owner** (2026-12-09)
- Supersedes the "block messaging until review" position for Milestone 2 and
  the framing part of Milestone 3. It does not reopen any other gate.
- Related: ADR 0001 (device signature), ADR 0003 (draft COSE v2), ADR 0006
  (time and text semantics), ADR 0008/0012 (owner decision ledger and exact
  replay, still unimplemented), ADR 0010 (clock trust boundary).

## Context

The repository deliberately blocked message encryption and network transport
until the enrollment protocol review closed. The product requirement is a
private, decentralized, end-to-end encrypted family messenger, and that
requirement cannot be met while every messaging decision stays open. The
project owner therefore instructed the implementation to proceed for messaging
only, on the condition that each decision below is written down, implemented
with fail-closed defaults, and covered by reproducible tests.

The owner decision is narrow:

- **In scope now:** pairwise end-to-end message content encryption, its
  envelope, the transport framing layer, and the message-domain contracts.
- **Still out of scope:** radio transports may be implemented next against the
  boundary in `core:transport`, but the app still has no BLE or Wi-Fi Direct
  implementation, no chat UI, no message persistence tables, no membership
  resolver, no revocation, and no recovery.

## Decisions

### D1 — Conversations are pairwise, not group keys

Each conversation is between exactly two device identities inside one family
space. A message is sealed once per recipient device. Group messages are a fan
out over pairwise conversations; there is no shared family-wide content key.
Rationale: a group key cannot be rotated cheaply when one device is removed,
and a pairwise key keeps every ciphertext scoped to two devices.

### D2 — One separate P-256 ECDH agreement key per device

- The agreement key is a P-256 EC key created in Android Keystore with
  `PURPOSE_AGREE_KEY` only. It is never used for signing, and the existing
  device signing key is never used for key agreement.
- The agreement key ID is a domain-separated SHA-256 fingerprint over the
  X.509 `SubjectPublicKeyInfo` bytes (`FamilyMesh:agreement-key:v1\0`).
- A peer learns the agreement key through a `SignedAgreementKeyBinding`
  signed by the device signing key. The binding is verified against the
  signing public key of the matching authenticated-device record before the
  key is used.
- A missing or invalid agreement key is reported as a typed failure. It is
  never replaced silently and never downgraded to an unauthenticated exchange.

### D3 — Key derivation is HKDF-SHA-256 (RFC 5869)

- `PRK = HMAC-SHA-256(salt, ECDH shared secret)` with the fixed label
  `FamilyMesh:conversation-salt:v1\0`.
- `key = HKDF-Expand(PRK, info, 32)` with
  `info = "FamilyMesh:conversation-key:v1" | 0x00 | familySpaceId | 0x00 |
  lower(deviceKeyIdA, deviceKeyIdB) | 0x00 | higher(...)`.
- Both devices sort the two device key IDs, so both derive the same key from
  the same ECDH secret. The family ID is inside `info`, so a key never
  crosses families.
- Reproducible evidence: RFC 5869 Appendix A.1 and A.3 are unit tests
  (`HkdfSha256Test`), so the KDF is checked against the specification and
  not only against itself.

### D4 — Content encryption is AES-256-GCM with a bound header

- Key: 256 bits from D3. Nonce: 96 random bits per message, supplied by the
  envelope. Tag: 128 bits.
- Associated data is a domain-separated, length-prefixed header containing the
  family space ID, sender device key ID, recipient device key ID, message ID,
  and send time (`FamilyMesh:message-envelope:v1\0`).
- Any change to those fields makes decryption fail with
  `MessageContentException.AuthenticationFailed`. The content cipher never
  derives a key and never authenticates a device.

### D5 — Envelope is `FMM1.`, and COSE stays deferred

- The message envelope is a bounded, versioned, length-prefixed binary payload
  in canonical unpadded Base64URL text with an `FMM1.` prefix, matching the
  existing `FMER1.` / `FMOD1.` / `FMJA1.` transfer family.
- ADR 0003's COSE v2 profile remains a draft. It is **deferred, not
  rejected**: FamilyMesh has no second implementation and no external
  implementation to interoperate with today, so a COSE migration would add
  surface without a counterpart. COSE interoperability becomes a hard
  requirement before any third-party or cross-language client is accepted.
- Key IDs, signature encoding, and canonical Base64URL rules stay exactly as
  already implemented for enrollment; this ADR adds no second convention.

### D6 — v1 has static pairwise keys and therefore no forward secrecy

- The conversation key is static for the lifetime of the pair and family. This
  is an explicit, recorded limitation: compromising one device exposes the
  content of its pairwise conversations, past and future, to that peer.
- Compensating controls: pairwise scope, family binding, `DELIVERED`/`FAILED`
  states separated from content, bounded plaintext size (4096 bytes), and the
  requirement to rotate the key pair whenever membership changes.
- The next cryptographic increment is a symmetric ratchet with persisted
  counters and a defined key-loss/recovery rule. It is not claimed here.

### D7 — Replay protection is per-sender message ID plus a bounded time window

- A sender-generated message ID is unique per sender; the receiver keeps a
  dedupe record per `(senderDeviceKeyId, messageId)` and never stores a second
  message with the same identity.
- A message whose signed send time is more than five minutes in the future, or
  older than thirty days, is rejected before decryption.
- There are no sequence numbers in v1. Because the key is static, a replayed
  envelope decrypts successfully; only the dedupe record prevents a second
  local message. This is why the ratchet and a durable replay record are the
  next required steps.

### D8 — Transport is untrusted, serverless, and byte-oriented

- A message envelope is carried as opaque bytes. A frame is a bounded header
  (`version`, 16-byte random transfer ID, chunk index, chunk count, payload
  length) plus a payload of at most 512 bytes, with at most 256 chunks and at
  most 128 KiB per transfer.
- A transport may drop, delay, replay, or reorder frames. Reassembly rejects
  duplicate chunks, a changed chunk count, an out-of-range index, and an
  oversized total. Reassembly proves nothing about authenticity.
- Peer-to-peer only: BLE and Wi-Fi Direct are the selected links, with no
  relay and no central backend. Transport security is not a replacement for
  end-to-end encryption.

### D9 — Time stays a signed statement, never an authorization input

- The send time is inside the authenticated header. Local receipt time is
  recorded separately and is not signed.
- The five-minute future bound and the thirty-day age bound in D7 are local
  acceptance policy, evaluated against the device clock boundary described in
  ADR 0010. A clock error causes a visible rejection, never a silent
  acceptance and never a permission change.
- Ordering in the UI uses the signed send time; it is not a security decision.

### D10 — Authorization remains fail-closed

- The message layer must resolve a peer from a verified authenticated-device
  record before it seals or opens content for that peer.
- `DenyAllFamilyMembershipResolver` remains the default. This ADR does not
  create a production resolver, does not grant family membership, and does not
  make an authenticated-device row a globally current membership proof.
- Local member-list metadata is still not identity and not authorization.

## Consequences

Implemented by this ADR, with unit tests:

- `core:crypto`: agreement-key boundary, agreement-key fingerprint, signed
  agreement-key binding, HKDF-SHA-256, conversation-key derivation,
  AES-256-GCM content cipher, `FMM1.` envelope codec, sealing/opening suite.
- `core:transport`: frame codec, fragmentation, reassembly, transport
  contract, loopback transport for tests.
- `core:common`: pairwise conversation, message, delivery-state, and
  messaging-repository contracts.
- `CanonicalBase64Url` and `P256PublicKeyParser` are now shared across
  modules instead of being module-internal.

Not implemented, and not claimed:

1. A BLE or Wi-Fi Direct transport implementation, and any discovery UX.
2. Room tables for conversations and messages (schema v8) plus migration.
3. A chat UI and wiring of the new modules into the Koin graph.
4. A symmetric ratchet, key rotation on membership change, and a durable
   replay record.
5. A verified membership resolver, device removal, revocation propagation,
   ownership transfer, and recovery.
6. Android instrumentation coverage for Keystore ECDH and for the new Room
   schema.

## Verification plan

1. `gradle testDebugUnitTest` must pass for `:core:crypto` and
   `:core:transport` on the GitHub Actions Ubuntu/JDK 17/Gradle 8.13 image.
2. `gradle assembleDebug` must still pass, proving the new modules compile as
   Android libraries under API 31.
3. Android instrumentation must later prove that this device creates an
   agreement key, that `KeyAgreement` works with it, and that a real pair of
   devices derives the same conversation key.
4. A threat model of the complete message path (compromised device, replayed
   frame, clock manipulation, database tampering, lost agreement key) remains
   required before this is called production-ready.
