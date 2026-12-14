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

## Why now, and what is missing

The client side is a `MeshTransport` implementation plus a channel-ID
exchange that rides inside the same QR the pairing ceremony already prints.
What is genuinely missing is a hosted endpoint: a small stateless WebSocket
relay (any cloud runtime, a few hundred lines) that this device-side code can
point at. Building the server is not possible from this repository alone; the
design above is the contract such a server must satisfy, and a future ADR will
record the concrete deployment.

## Consequences

- The `MeshRadio` enum gains `INTERNET_RELAY`; `MeshRuntime` treats it like any
  other transport.
- The pairing screen offers "send over the internet" next to "show the QR"
  once a relay endpoint is configured.
- Security review gates: confirm the relay cannot strip or substitute frames
  in a way the message layer does not already survive (it cannot: signatures
  and AEAD cover every payload), and confirm channel IDs never carry family
  IDs or keys.
