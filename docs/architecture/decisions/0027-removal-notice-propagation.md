# ADR 0027 — Device-removal notices and propagation

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0021 (device removal), ADR 0018 (device-local resolution),
  ADR 0015/0024/0025 (messaging crypto, receipts, ratchet), ADR 0022 (signed
  artifacts carry their key).

## Context

ADR 0021 implemented removal only on the acting installation: it deleted the
removed device's record, agreement key, conversation, and chains from one
device. Every other device in the family kept the removed device as a valid
peer, so it still accepted its messages and still sent to it. That made
"removal" a local statement on a family that otherwise kept the old belief.

## Decisions

### D1 — The owner signs one `FMRM1.` notice

`SignedDeviceRemovalNotice` names the family, a removal ID, the removed device
key ID, the owner's device key ID and signing public key, an issue time, and a
seal-by time. It is signed by the owner's device key over all of these fields.

`DeviceRemovalNoticeVerifier.verifySelfConsistent` checks only the text: the
embedded key's fingerprint must equal the claimed owner device key ID and the
signature must hold. `verify` additionally requires that key to equal the owner
this device already pinned, so a well-formed notice from another key is
refused.

The envelope is bounded (`MAX_TEXT` 4000, payload 2048) and stands alone, like
`FMIV1.` and `FMRC1.`, so a notice can also be carried by hand.

### D2 — Only the pinned initial owner may send one

`RemovalPropagationService` refuses on any device that is not the initial
owner pinned in its own database, and it refuses when there is no pinned owner.
It signs one notice per removal and seals it separately for every remaining
authenticated device, so one removal produces one notice and N envelopes.

The default lifetime is seven days, so a device that is offline today can still
apply the notice later. A shorter window would make a removal expire unnoticed,
which is worse than a long one for an artifact that only ever removes.

### D3 — The notice travels as a sealed `REMOVAL` content type

`MessageContentType.REMOVAL` is appended after `MESSAGE` and `RECEIPT` because
the envelope serializes the ordinal; the first two keep their numbers. The
notice text is the plaintext of a normal sealed envelope, sealed through the
pairwise ratchet chain with `ConversationRatchetService`, so:

- only a device that holds the pairwise key can read it;
- the removed device cannot receive it or read it;
- counter handling, replay protection, and the size bounds are the ones the
  chat path already uses.

`MessageReceiveService` returns `RemovalNoticeReceived(noticeText)` for that
content type and stores nothing: applying a notice is a separate authorized
step, not a chat message.

### D4 — Acceptance re-checks everything and is idempotent

`RemovalNoticeAcceptanceService` accepts a notice only when:

1. this installation pinned an initial owner for that family;
2. the notice verifies self-consistently;
3. the notice's owner device key ID equals the pinned owner;
4. the embedded key equals the pinned owner key when one is stored; and
5. the notice is inside its window at the current time.

It then calls `DeviceRemovalService` with the owner as the actor, so the
`REVOKE_MEMBER` authority check, the "owner cannot be removed" rule, and the
cleanup of the record, agreement key, conversation, and chains are the ones
ADR 0021 already implemented. A notice for a device this installation does not
know is `AlreadyRemoved`, so a replay changes nothing.

### D5 — Propagation is invoked from the removal action

The chat screen's "remove device" action, after a successful local removal,
asks the propagation service for the envelopes and offers each one to the
running transport. Results are shown as text: how many devices received a
notice, whether this device is not the owner, or whether no peer key was
stored yet.

## Consequences

Verified by unit tests only:

- `SignedDeviceRemovalNoticeTest` covers the signature, the embedded-key
  binding, a swapped key, a changed removed device, the window, the
  owner-as-target refusal, the text round trip, and malformed text.
- `RemovalNoticeAcceptanceServiceTest` covers an applied notice, a repeated
  notice, another signer, an unknown family, an expired notice, a tampered
  notice, and a notice that does not match the pinned key.

Not implemented and not claimed:

- No removal ledger and no delivery guarantee: a device that never receives a
  notice keeps its old records, and the removed device keeps whatever data it
  already had.
- No key rotation or chain reset. A removed device that kept its old chain can
  still decrypt messages that were sealed to it before the removal; closing
  that needs the Diffie-Hellman ratchet ADR 0025 lists as missing.
- No self-leave flow: the removed device is not told to delete its own state.
- The BLE transport and the Compose screens behind this path have never run on
  a device or an emulator.
