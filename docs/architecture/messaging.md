# Messaging Foundation

This document describes the message path implemented by ADR 0015. It is the
library layer only: there is no chat UI, no radio transport, no message
database, and no membership resolver yet.

## Module boundaries

- **core:common** — pairwise `Conversation`, `ChatMessage`,
  `MessageDeliveryState`, and the `MessagingRepository` contract.
- **core:crypto** — P-256 ECDH agreement key, signed agreement-key binding,
  HKDF-SHA-256, conversation-key derivation, AES-256-GCM content cipher, the
  `FMM1.` envelope, and the sealing/opening suite.
- **core:transport** — frame codec, fragmentation, reassembly, the
  `MeshTransport` contract, and a loopback transport for tests.
- **core:identity** — the device signing key, signature codecs, and the
  enrollment workflow. It does not carry message content.

## Path of one outgoing message

1. The caller resolves the peer from a verified authenticated-device record and
   supplies the peer agreement public key that came with a verified
   `SignedAgreementKeyBinding`.
2. `MessageCipherSuite` derives the ECDH shared secret, derives the pairwise
   conversation key, and seals the plaintext with AES-256-GCM.
3. The result is a `SealedMessage` holding the family ID, both device key IDs,
   the message ID, the send time, the nonce, and the ciphertext.
4. `SealedMessageTextCodec` can express it as `FMM1.` text for manual
   transfer, and `MeshFrameCodec` splits the bytes into bounded frames for a
   BLE or Wi-Fi Direct link.

## Path of one incoming message

1. Frames are reassembled by transfer ID. Duplicate, changed, or oversized
   transfers are rejected; reassembly proves no authenticity.
2. The envelope is decoded. A non-canonical Base64URL alias, an unsupported
   version, a wrong domain, or trailing bytes are rejected.
3. The receiver checks that the message is addressed to its own device key and
   that the sender is a known conversation peer.
4. The sender's send time is checked against the local acceptance window (five
   minutes in the future, thirty days of age) and the message ID is checked
   against the local dedupe record.
5. `MessageCipherSuite` derives the same conversation key and opens the
   ciphertext. Header or content tampering fails with
   `MessageContentException.AuthenticationFailed`.

## Known limitations

- The pairwise key is static, so there is no forward secrecy yet.
- A replayed envelope decrypts; only the local dedupe record prevents a second
  stored message. The ratchet and a durable replay record are next.
- There is no radio transport, no message persistence, and no UI wiring.
- There is no verified membership resolver, no device removal, no revocation,
  and no recovery. Authorization stays fail-closed.
- The `FMM1.` envelope is not the proposed COSE wire format; see ADR 0015 D5
  for the deferral and its condition.


## Local message store

Room version 8 adds three tables (ADR 0016):

- `conversations`, keyed by `(familySpaceId, peerDeviceKeyId)` with a unique
  `conversationId`.
- `chat_messages`, keyed by the sealed message ID, so a replayed envelope
  cannot create a second row. The body is local plaintext only.
- `peer_agreement_keys`, keyed by `(familySpaceId, deviceKeyId)`, holding one
  verified agreement key per peer. A second key is a conflict, not an
  overwrite.

The ADR 0008/0012 owner decision ledger moves to a later schema version; ADR
0016 supersedes only its version number.

## Send pipeline

`MessageSendService` seals the body, stores the message as `QUEUED`, and then
offers the `FMM1.` bytes to `MeshTransport.send`. `SENT` means the transport
accepted the bytes, not that the peer received them. An unreachable peer keeps
the row `QUEUED`; a rejected payload marks it `FAILED`.

## Receive pipeline

`MessageReceiveService` refuses a payload before decryption when the text, the
envelope, the family, the transport peer identity, the recipient device, the
signed send time, or the message ID does not check out. It then requires a
stored verified agreement key for the sender, authenticates the content, and
only after that writes the message as `DELIVERED`.

## Retry of queued messages

`MessageDeliveryService.flush` re-offers the queued outgoing messages of one
conversation to the peer. Each message is re-sealed with its existing message
ID, so the receiver's dedupe still matches and the stored timestamp is
unchanged. Flushing stops at the first message the transport cannot accept, so
ordering is preserved and nothing is marked `SENT` without being handed to the
transport. There is no automatic worker yet: the chat screen triggers the
flush, and there is still no acknowledgement envelope.

## Still missing

- Chat UI and delivery-status surface.
- Radio transport, retry worker, and flush of queued messages on reconnect.
- Membership resolver, invitations, device removal, revocation, recovery.
- Symmetric ratchet, key rotation, and multi-device replay scope.
