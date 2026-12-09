# ADR 0030 — Wi-Fi Direct transport and one shared link frame

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0017 (BLE transport), ADR 0015 (transport boundary), ADR 0027
  (removal notices carried over the mesh).

## Context

The product lists two serverless links, Bluetooth LE and Wi-Fi Direct, but only
BLE had a transport. The BLE transport also owned a link codec whose name said
"BLE" while its wire format is not BLE-specific: a claimed sender device key ID
plus one `MeshFrame`.

## Decisions

### D1 — The link frame is shared and no longer BLE-specific

`BleLinkCodec`/`BleLinkFrame` became `MeshLinkCodec`/`MeshLinkFrame`, with the
same bytes and version. The claim is still untrusted, and the message layer
still compares it with the envelope sender. The BLE transport and its tests were
updated with the rename; nothing on the wire changed.

### D2 — A byte stream needs its own framing

A GATT write keeps its boundaries; a TCP stream does not. `LinkFrameStream`
writes each link frame as a four-byte big-endian length followed by that many
bytes, and reads a frame only once its whole body has arrived. The length is
bounded by `MeshLinkCodec.MAX_LINK_FRAME_BYTES`, so a peer cannot make this
device allocate an arbitrary buffer, and a half-written frame is an error
rather than a truncated payload.

### D3 — Wi-Fi Direct forms one group, then carries the same frames

`WifiDirectMeshTransport` discovers peers, joins one Wi-Fi Direct group, and
runs the mesh over TCP:

- the group owner listens on port 8988 and accepts connections;
- every other member connects to the group owner's address, retrying a bounded
  number of times while the group settles;
- each side opens a stream with one reserved hello frame that carries its
  device key ID, so a link is bound to a device key ID rather than to a MAC
  address or a group role;
- a stream that claims this device's own ID, a second identity, or nothing is
  dropped.

Data, fragmentation, reassembly, and the untrusted-input rules are the ones
the BLE transport already uses, because both link streams carry `MeshFrame`s.

### D4 — One radio at a time

`MeshRuntime` takes a `MeshRadio` (`BLUETOOTH_LE` or `WIFI_DIRECT`) on its
first start and keeps the transport it created, so two radio stacks never run
against the same message state. The chat screen offers both, requests
`NEARBY_WIFI_DEVICES` on API 33+ or `ACCESS_FINE_LOCATION` below it, and says
that the chosen path stays until the runtime restarts.

The manifest adds both permissions with `neverForLocation`/`maxSdkVersion`
bounds and marks Wi-Fi Direct as optional hardware.

## Consequences

- Unit tested: the shared link codec (its earlier cases, renamed) and the
  stream framing (two frames back to back, a clean end of stream, a frame cut
  in half, and an oversized length).
- Not tested: the transport itself. Wi-Fi Direct group formation, group-owner
  sockets, and the hello handshake have never run on a device or an emulator,
  so this transport is `IMPLEMENTED_UNVERIFIED` like the BLE one.
- No relay, no internet transport, no peer discovery beyond the platform's
  own group formation, and no transport-level encryption. Confidentiality and
  authenticity still come only from the sealed envelope.
- Removing a device, propagating a notice, and every message path work over
  either radio without change, because both implement `MeshTransport`.
