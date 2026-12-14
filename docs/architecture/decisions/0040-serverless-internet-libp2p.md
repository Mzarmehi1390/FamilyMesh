# 0040. Serverless internet transport (libp2p)

Date: 2026-02-25
Status: Accepted

## Context

The family asked for the internet path to work the way Zemzeme works: phones
in different networks find each other and tunnel to each other directly, with
no server of our own. Zemzeme is an open-source fork of bitchat whose second
transport layer is libp2p (a Go library shipped through gomobile as
`golib.aar`): peers discover each other on a public DHT, connect directly
through NATs with ICE, and exchange messages on GossipSub topics. The family
chose to reuse that library.

## Decision

A fifth `MeshTransport`, `Libp2pMeshTransport` in the app module, wraps the
same `golib.aar` Zemzeme ships:

- **Identity.** A libp2p key is generated once per installation
  (`Golib.generateNewKey`) and kept in device-local preferences. It is a
  transport address, not a trust anchor: the device's Ed25519 key and the
  sealed envelope still carry all identity and confidentiality.
- **Discovery and delivery.** One GossipSub topic per family
  (`fm1-<family space ID>`), read from the family list at start. Members
  find the topic through the public DHT bootstrap nodes (the ones libp2p
  configures by default) and deliver envelopes on it; a periodic
  empty-payload announce lets members map device key IDs to libp2p peer IDs.
- **Wire format.** `FMW1|<device key ID>|<base64 sealed envelope>` — one
  bounded line, refused in full when any part deviates. The device key ID
  rides outside the sealed bytes because a libp2p peer ID is not the identity
  the message layer verifies; the claim stays untrusted exactly like every
  other transport's sender claim (ADR 0015).
- **Sends** go through `connectAndSendMessage`, which discovers the peer via
  the DHT when no stream is open. An unknown peer maps to `PeerUnavailable`,
  and the delivery queue retries when the peer announces.
- **Duplicate suppression.** Gossip can deliver one envelope more than once;
  a small recent-hash cache drops repeats. The message layer's own replay
  guards remain the real boundary.
- **The relay (ADR 0038) stays** as the fallback for networks that block the
  DHT, and the LAN tunnel (ADR 0039) stays the same-network path.

## Consequences

- The internet path needs no server of our own; it leans on libp2p's public
  bootstrap nodes, the same dependency Zemzeme uses.
- The binary `golib.aar` (20 MB) is vendored from Zemzeme's repository and
  upgrades with it; its Go code is outside this repo's review surface, which
  is acceptable because it handles no plaintext — every payload it carries is
  already sealed.
- Topics are read once per start; a family joined after the P2P radio came up
  is reachable after the radio restarts (closing and reopening the app).
