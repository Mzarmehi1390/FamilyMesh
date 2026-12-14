# 0038 — Secure internet relay

Date: 2026-11-05
Status: Accepted (design); implementation deferred until a hosted endpoint exists

## Context

Every transport so far (ADR 0017 BLE, ADR 0030 Wi-Fi Direct) only reaches a
peer within radio range. Two family members in different cities cannot
exchange anything until they meet. The user asks for a secure internet relay
so pairing and messaging work over the internet as well.

## Decision

1. **A relay is one more untrusted transport.** It implements the existing
   [MeshTransport](../../../core/transport/src/main/java/com/familymesh/core/transport/MeshTransport.kt)
   contract and carries the same opaque, bounded link frames. No relay-specific
   crypto: confidentiality and authenticity already come from the sealed
   envelope (`FMM1.`) and the signed enrollment artifacts. A malicious relay can
   drop, delay, duplicate, or reorder — the message layer already treats every
   delivered byte as untrusted input.
2. **Wire shape:** one WebSocket per device. The client connects to
   `wss://<host>/v1/relay` and subscribes to channels named by opaque random
   channel IDs (pairing channels and conversation channels). Frames are the
   existing link frames; the relay is a byte pipe and never sees plaintext.
3. **Pairing over the relay** replaces the four QR hops when the two phones are
   not in the same room: the join code, the decision, and the acceptance are the
   same signed texts, posted to a pairing channel that lives for at most 15
   minutes and dies with the ceremony. The fingerprint comparison stays a
   human act: it is compared over a second channel (a voice call), not trusted
   to the relay.
4. **No relay, no failure:** the app works fully offline-first. The relay is an
   additional radio next to BLE and Wi-Fi Direct, chosen when the mesh has no
   peer and the device has internet. The server must never be a requirement for
   local family use — that is the product's core promise.
5. **Privacy floor for the server:** it stores nothing beyond in-flight frames
   (no database), keeps no logs of channel IDs or payloads, and rate-limits by
   connection. Because payloads are end-to-end, the operator learns only
   channel IDs, sizes, and timings.

## Status update — client implemented (2026-02-25)

`InternetRelayTransport` in `:core:transport` implements the client half of
this design over OkHttp WebSockets: binary frames `[version][sender-ID
length][sender ID][payload]`, a hello frame that registers the device's key ID
with the relay, peers learned from inbound frames, a failed-closed start
without an endpoint, and no relay-specific crypto. `MeshRadio.INTERNET_RELAY`
exists, the endpoint is a persisted setting (`RelaySettings`) asked in a
dialog on first use, and the manifest carries `android.permission.INTERNET`.
The route test in `InternetRelayTransportTest` proves two transports exchange
exact bytes through a fake relay. The relay server itself still needs to be
deployed; without it, choosing the internet radio fails closed.

## Consequences

- The `MeshRadio` enum gains `INTERNET_RELAY`; `MeshRuntime` treats it like any
  other transport.
- The pairing screen offers "send over the internet" next to "show the QR"
  once a relay endpoint is configured.
- Security review gates: confirm the relay cannot strip or substitute frames
  in a way the message layer does not already survive (it cannot: signatures
  and AEAD cover every payload), and confirm channel IDs never carry family
  IDs or keys.
