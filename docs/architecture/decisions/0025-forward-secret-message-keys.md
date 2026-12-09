# ADR 0025 — Forward-secret message keys (symmetric ratchet)

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0015 (message crypto), ADR 0024 (sealed receipts), ADR 0021
  (device removal).

## Context

The pairwise conversation key is static. Every message uses the same key, so
one compromised device exposes every past and future message of that
conversation. That is the largest remaining cryptographic gap, and it was
recorded as such when the messaging foundation was accepted.

## Decision

### D1 — One chain per direction, seeded from the pairwise key

Each direction gets its own chain:
`chain = HKDF(conversationKey, "ratchet-direction" | sender | recipient)`.
Both devices derive the same chain for the same direction without exchanging
anything, and the two directions never share a key.

### D2 — A message key is used once and then deleted

For counter `n`:
`messageKey(n) = HKDF(chain_n, "ratchet-message" | n)` and
`chain_(n+1) = HKDF(chain_n, "ratchet-chain" | n)`.
HKDF is one-way, so after the chain moves forward the earlier message key
cannot be recomputed. Deleting the old chain state is therefore real forward
secrecy for sent messages, not a naming claim.

### D3 — Skipping forward is bounded and lossy

A receiver may skip up to 256 counters to open a message that arrives ahead
of the current position, then discards the skipped keys. A message that
arrives later with a lower counter cannot be opened. That is an explicit
trade for a first ratchet step: no skipped-key storage, no unbounded memory,
and a visible failure instead of a silent rewind. The bound is a constant, so
it is a review question rather than a hidden behaviour.

### D4 — The envelope carries the counter in its authenticated header

`FMM1.` gains a ratchet counter next to the content type, inside the header
covered by the AEAD associated data, so a counter cannot be changed without
breaking decryption. The static pairwise key becomes only the seed for the
chains; it never encrypts a message body once the ratchet is wired.

### D5 — Chain state is persisted, and a missing chain fails closed

The chain state per conversation and direction belongs in Room (schema v11,
next step). If the state is missing or unreadable, the device refuses to
open the message rather than falling back to the static key, because a silent
downgrade would remove the guarantee.

### D6 — Limits that are not claimed

- No Diffie-Hellman ratchet, so there is no post-compromise recovery: a
  device compromised today stays compromised until a new key is established.
- A device removal still does not rotate the pairwise key or the chains of
  the remaining peers.
- Delivery receipts use the same envelope and will follow the same chains.

## Consequences

- Implemented: `SymmetricRatchet` with direction chains, message keys, chain
  steps, the skip bound, and unit tests for symmetry, direction separation,
  counter separation, advancing, backwards refusal, the skip bound, and
  defensive copies.
- Implemented: the ratchet counter in the authenticated `FMM1.` header and
  associated data, `MessageCipherSuite.sealWithKey` / `openWithKey`, and
  `Room` schema v11 `conversation_chains` with its migration and tests.
- Implemented: `ConversationRatchetService`, which seeds both directions from
  the pairwise key, seals with the chain message key, advances and rewrites
  the chain, refuses a message behind the chain, and fails when the state is
  missing instead of falling back to the static key. Tests cover two devices
  through their chains, a message behind the chain, the skip bound, and
  independent directions.
- Wired: `MessageSendService`, `MessageReceiveService`, and
  `MessageReceiptService` take an optional ratchet service, `MeshRuntime`
  builds them with it, and a discarded message key is a typed receive result
  instead of a silent failure. Callers without a ratchet keep the static
  path, which is what the older unit tests exercise.
- The app therefore opens and seals through the chains. A device that loses
  its chain state refuses to send or open on that conversation rather than
  falling back to the static key.
- Still not claimed: post-compromise recovery (no Diffie-Hellman ratchet),
  key rotation after a device removal, and any recovery flow.
