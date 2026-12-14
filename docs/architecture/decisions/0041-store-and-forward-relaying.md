# 0041. Store-and-forward relaying across the family mesh

Date: 2026-02-25
Status: Accepted

## Context

Direct links reach only the devices in range. When the recipient is two hops
away — the family member's phone in the next room, connected to neither — the
message stays queued until they meet. Zemzeme (through bitchat) carries
messages through nearby devices; the family asked for the same.

## Decision

A device forwards an envelope that is not addressed to it. The sealed
envelope already names its recipient in its plaintext header
(`SealedMessageTextCodec`), so routing needs no envelope change and no
decryption anywhere along the path:

- **Direct sends are unchanged.** The sealed envelope remains the whole
  payload; only a device that relays wraps it in a `MeshRelayFrame` record:
  `[magic "FMF1"][1B version][1B TTL][sealed envelope]`.
- **The relay loop lives in `MeshRuntime`**, the one place every inbound
  payload passes: unwrap a relay record, read the envelope header, and if the
  recipient is another member, re-wrap with TTL − 1 and send to every other
  connected link. An envelope addressed to this device enters the decrypt
  loop exactly as before.
- **The hop count starts at 3** and the record dies at zero. A per-runtime
  marker cache (`recipient|messageId`, capped) refuses repeats, so a
  duplicate or looping copy is dropped without reaching the decrypt loop.
- **The author's claim is restored from the envelope header** when a relayed
  envelope arrives: the link claim of a relay record is the relayer, not the
  author, and the receive loop verifies the envelope against the author's
  keys anyway. A middle device cannot forge or read anything — the envelope's
  authentication covers sender, recipient, and body (ADR 0015), and the
  static/ratchet key binding fails for anyone else.
- **Non-message artifacts ride along unchanged**: receipts, rekeys, and
  removal notices are ordinary sealed envelopes, so they relay identically.

## Consequences

- A message reaches a member through an intermediate family phone; the
  libp2p topic mesh (ADR 0040) provides the same property on the internet
  path through GossipSub itself.
- A middle device spends its battery for the family: forwarding happens only
  while a radio is running, and the TTL plus the marker cache keep the work
  bounded.
- The envelope header is plaintext by design (ADR 0015): using it for routing
  exposes the same metadata the direct link already exposed, and nothing more.
