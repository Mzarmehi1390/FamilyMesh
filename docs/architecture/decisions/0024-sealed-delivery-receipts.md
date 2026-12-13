# ADR 0024 — Sealed delivery receipts

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0015 (message crypto), ADR 0016 (message store and pipeline).

## Context

`MessageDeliveryState.DELIVERED` was written when a device received a message,
so the sender's own copy never became `DELIVERED`. The chat screen marked an
outgoing message `SENT` and nothing ever confirmed that the peer stored it. A
transport write with response confirms one hop, not that the peer accepted and
stored the message under its own rules.

## Decision

### D1 — A receipt is a sealed envelope, not a transport acknowledgement

The receiving device sends a second sealed envelope whose plaintext is a
canonical receipt: the family space, the message ID that arrived, and when it
was stored. It is sealed with the same pairwise conversation key, so only the
peer can read it or produce it, and it reveals nothing to the transport.

### D2 — The envelope gains a content type

`FMM1.` now carries a content type in its header, and the type is inside the
authenticated header, so it cannot be changed without breaking decryption.
Two types exist: `MESSAGE` and `RECEIPT`. This changes the unshipped v1
envelope; no stored artifact predates it.

### D3 — DELIVERED means the peer stored the message

The sender marks a message `DELIVERED` only after it opens a receipt that
names a message it stored and sent itself. A receipt for an unknown message,
another family, or a message this device did not send is refused. It still
does not mean a person read the message; there is no read state.

### D4 — Receipts do not bypass the acceptance rules

A receipt envelope goes through the same checks as any envelope: canonical
text, family, transport peer identity, recipient device, time window, a
verified peer agreement key, and authentication. Only then is the receipt
payload read.

### D5 — A receipt is idempotent and not stored

Receipts are not kept in a table. Replaying one simply confirms the same
message again, and the update is a no-op once the state is `DELIVERED`. A
receipt that names a message the sender no longer has is refused, which keeps
a removed conversation from resurrecting state.

## Consequences

- Implemented: `MessageContentType`, the receipt payload with a bounded
  codec, the content type in the envelope header and associated data,
  `MessageCipherSuite.openContent`, receipt handling in the receive service,
  `MessageReceiptService`, and the chat screen sending a receipt for every
  stored message.
- Tests: the pipeline stores a message, the receiver sends a receipt, and the
  sender's stored message becomes `DELIVERED`; an unknown target is refused;
  the envelope round trip keeps the content type.
- Not implemented: a delivery deadline, a receipt for a message that was
  queued and later resent, and any cross-device synchronization of delivery
  state.

## Extension — sealed read receipts (implemented 2026-02-24)

The chat screen sends a second kind of sealed envelope when it opens a
conversation and found unread incoming messages: a `READ` content type whose
plaintext is a bounded `ReadReceipt` — the family space and a watermark time.
The receiving device marks its own outgoing messages of that conversation
`READ` when they were sent at or before the watermark and were `SENT` or
`DELIVERED`; queued messages stay queued (they never left, so the peer could
not have read them) and failed stay failed. READ never demotes: a late
delivery receipt is a no-op on a message already READ.

The watermark is the peer's word over the pairwise key, like every receipt: it
proves nothing about a person, and opening the chat again later sends a fresh
watermark, so an unreachable peer is caught up the next time. The `READ` state
was appended to `MessageDeliveryState` last, so stored state strings keep
their meaning, and no schema migration is needed — the delivery state column
already holds a string.
