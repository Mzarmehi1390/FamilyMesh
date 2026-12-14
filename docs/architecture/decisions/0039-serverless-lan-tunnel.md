# 0039. Serverless local-network tunnel (LAN TCP)

Date: 2026-02-25
Status: Accepted

## Context

The internet relay (ADR 0038) carries the mesh across networks, but it needs a
deployed WebSocket endpoint. The family asked for the opposite case to exist
with nothing deployed at all: phones that find each other and tunnel to each
other by themselves. Two phones on one Wi-Fi network can do exactly that —
the network itself is the only infrastructure, and no server of any kind is
involved. A phone on a different network (mobile data to a home Wi-Fi) cannot
be reached this way: NAT hides both ends, and finding a peer across the
internet requires a rendezvous somewhere. That is the one job left for the
relay.

## Decision

A fourth `MeshTransport`, `LanTcpMeshTransport` in `:core:transport`, runs
entirely on the local network:

- **Discovery by UDP broadcast.** Every four seconds each device broadcasts a
  small announce on `255.255.255.255:8993`: `[magic "FMLN"][1B version][2B
  key-ID length][key ID][2B TCP port]`. A listener bound to 8993 receives
  announces, refuses anything that is not exactly one announce, ignores its
  own, and dials every announced device it does not already have a link to.
- **Direct TCP tunnels.** Each device also listens on TCP 8992 and accepts
  dials. A tunnel carries the same bounded link frames as BLE and Wi-Fi
  Direct (`LinkFrameStream` over `MeshLinkCodec`), and a hello frame binds the
  tunnel to a device key ID on both ends.
- **One tunnel per peer.** Both sides dial at once, so two tunnels can exist
  for the same pair for a moment. The side with the greater device key ID
  keeps the tunnel it dialed and both sides close the other one; the rule is
  a pure function of the two key IDs, so the devices converge without
  coordination.
- **No Android dependency in the transport class.** It is plain JDK sockets,
  so the exchange test runs on the JVM: two transports on loopback join
  through the direct dial the discovery loop drives, and one envelope crosses
  with the exact bytes and the claimed sender, both directions.
- **The trust model does not move.** The tunnel is untrusted like every other
  link: it can drop, delay, duplicate, or reorder transfers, it is not
  encrypted, and its sender claim proves nothing. Confidentiality and
  authenticity stay in the sealed envelope (ADR 0015).
- **`MeshRadio.LAN_TCP` joins the runtime** with no permissions to request —
  it uses only the network the device is already on.

## Consequences

- Same-network devices connect with nothing configured and nothing deployed;
  the relay remains the only path across networks, and still fails closed
  without an endpoint.
- Networks with AP/client isolation block the broadcast or the dials; the
  transport then simply finds no peers, and the other radios or the relay
  carry the traffic.
- The announce and the discovery ports are fixed constants; they are not
  user settings, and a collision with another app's port fails the start
  closed rather than silently sharing a socket.
