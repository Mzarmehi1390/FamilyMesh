# ADR 0016 — Message store and message pipeline

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0015 (message crypto and transport framing), ADR 0008/0012
  (owner decision ledger), ADR 0009/0014 (Room and instrumentation).

## Context

ADR 0015 delivered pairwise encryption and bounded transport framing, but
nothing persisted a conversation or a message, so a decrypted envelope had
nowhere to go. The first product capability that needs persistence is a chat
conversation list and its messages, so the storage schema, the send pipeline,
and the receive pipeline are added together.

ADR 0012 reserved Room version 8 for a unified owner-issued decision ledger
plus an exact-FMJA1 replay digest. That work has never been approved or
implemented. Messaging cannot wait for it.

## Decisions

### D1 — Messaging tables take Room version 8

- Version 8 adds `conversations`, `chat_messages`, and `peer_agreement_keys`
  with an additive `7 → 8` migration. No existing column changes.
- The ADR 0008/0012 owner decision ledger and the exact-FMJA1 replay digest
  move to a later version (v9 or later) and must be re-proposed as an additive
  migration from v8. This supersedes the version number in ADR 0012 only; its
  semantics and its approval gate are unchanged.
- Until that migration exists, no owner decision ledger is persisted and no
  runtime behavior depends on one.

### D2 — Conversations are addressed by family and peer device

`conversations` is keyed by `(familySpaceId, peerDeviceKeyId)` with a unique
`conversationId`. Re-observing a peer therefore never creates a second
conversation, and an existing conversation ID is stable for the UI.

### D3 — A message is identified by its sealed message ID

`chat_messages` is keyed by `id`, which is exactly the message ID inside the
authenticated `FMM1.` envelope. Insert is ignore-on-conflict, so a replayed
envelope cannot create a second row. The body is stored as local plaintext
only; no ciphertext is persisted and no plaintext is logged.

### D4 — A peer agreement key is stored once and never silently replaced

`peer_agreement_keys` is keyed by `(familySpaceId, deviceKeyId)`. A second
verified key for the same peer is a conflict, not an overwrite. Replacement
requires a future reviewed rotation flow. The store records only keys whose
`signed agreement-key binding` verified against the peer's authenticated-device
record (`AgreementKeyAcceptanceService`).

### D5 — The send pipeline persists before it offers bytes

`MessageSendService` seals first, stores the message as `QUEUED`, then hands
the `FMM1.` text bytes to `MeshTransport.send`. `SENT` means the transport
accepted the bytes; it is not an acknowledgement from the peer. `PeerUnavailable`
leaves the row `QUEUED` for a later retry. `PayloadRejected` marks it `FAILED`.

### D6 — The receive pipeline trusts nothing until it authenticates

`MessageReceiveService` refuses, in order: malformed text, an invalid
envelope, another family, a sender that does not match the transport peer, a
message addressed to another device, a send time outside the accepted window,
a replayed message ID, a peer without a verified agreement key, and a content
that fails authentication. Only then does it store plaintext and mark the
message `DELIVERED`.

### D7 — Neither pipeline authorizes membership

Both services resolve a peer only from stored verified material, and neither
grants a role or permission. `DenyAllFamilyMembershipResolver` remains the
default and no invitation, removal, revocation, or recovery flow exists.

## Consequences

Implemented and covered by unit and instrumentation tests:

- `:core:storage`: three new tables, `MessagingDao`, `RoomMessagingRepository`,
  `RoomPeerAgreementKeyRepository`, migration `7 → 8`, and a migration test
  covering every start version `1..8`.
- `:core:messaging`: send and receive services, acceptance policy, and
  agreement-key acceptance.
- `:core:common`: `MessagingRepository` and `PeerAgreementKeyRepository`
  contracts.
- The whole path — seal, frame, transfer, reassemble, decode, authenticate,
  store — is tested in-process between two device identities.

Not implemented:

1. A chat UI, conversation list, or delivery-status surface.
2. A radio transport, retry worker, or queued-message flush on reconnect.
3. Owner-issued decision ledger and exact-FMJA1 replay digest (v9 or later).
4. Membership resolver, invitations, device removal, revocation, recovery.
5. A symmetric ratchet, key rotation, and a durable multi-device replay scope.
