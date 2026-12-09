# ADR 0017 — BLE mesh transport

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0015 (messaging crypto and transport framing), ADR 0016
  (message store and pipeline).

## Context

ADR 0015 fixed the transport boundary and the frame format but shipped only a
loopback implementation. A family messenger needs a real serverless link
between two Android devices, without a relay, an account server, or a cloud
backend.

## Decisions

### D1 — Bluetooth Low Energy is the first link

- One GATT service with a service UUID fixed in `:core:transport`.
  - an **identity** characteristic (readable) returns the device key ID as
    UTF-8 bytes, so a discovered Bluetooth address can be tied to a device
    identity instead of to a MAC address;
  - an **inbound** characteristic (writable) accepts bounded link frames.
- Devices advertise and scan for the same service UUID. A scan result triggers
  a client connection, a service discovery, and an identity read; the link is
  registered under the read device key ID.
- Wi-Fi Direct remains the planned second link behind the same contract. It
  is not implemented here.

### D2 — A link frame carries the claimed sender identity

A GATT write has no authenticated peer identity, so every chunk is wrapped in
a bounded frame: version, length-prefixed device key ID, then the transport
frame. The claim is **untrusted**: the receive pipeline compares it with the
envelope sender, and the content authenticates under the pairwise key. A forged
claim produces a refusal, not a readable message.

### D3 — The transport is neither encrypted nor authenticated

BLE link encryption, if the platform negotiates it, protects only one hop. It
is not the end-to-end guarantee. No plaintext, no conversation key, and no
private key material ever crosses the transport, which carries sealed
envelopes only. The transport may drop, delay, duplicate, or reorder a
transfer.

### D4 — Permissions fail closed

The caller requests `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`, and
`BLUETOOTH_CONNECT` at the UI boundary. Without them, or without an enabled
adapter, `start()` reports `FAILED` and every send reports `PeerUnavailable`.
The transport never crashes and never degrades to an unauthenticated path.
Scanning uses `neverForLocation`.

### D5 — One payload per transfer, one write per chunk

Payloads are fragmented with the existing 512-byte frame codec; the receiving
side reassembles before it emits a payload. Writes are serialized per link
with a mutex and a 10-second timeout, so a stalled peer cannot block the
sender indefinitely.

## Consequences and limits

- Implemented: `BleMeshTransport`, `MeshLinkCodec`, and link-claim tests.
- The BLE implementation is **not verified on hardware or an emulator yet**.
  GATT discovery, MTU behaviour, concurrent writes, and Android 12+ permission
  flows all need device tests before this can be called working.
- No Wi-Fi Direct link, no relay, no discovery UX, and no retry worker.
- No chat UI, no membership resolver, no invitations, removal, revocation,
  recovery, or ratchet.
