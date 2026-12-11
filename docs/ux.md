# User experience

Two references, kept apart on purpose:

- The **look** follows Telegram: a chat list as the home, day chips and bubbles
  with a time and a delivery mark, a rounded composer, and settings as a list of
  rows in the chat's header menu.
- The **flow** follows [zemzeme](https://github.com/whisperbit-labs/zemzeme-android)
  (MIT, a fork of bitchat for Android), because it solves the same problem: a
  private messenger with no account, no server, and a local radio mesh.

## What zemzeme does

Read from its README, not from its source:

1. Launch with no registration, grant the radio permission, pick a nickname used
   only locally and in messages.
2. The home screen is the local mesh: a `Bluetooth` group for nearby peers, with
   public geohash channels and private chats next to it.
3. One **+** button on the home screen starts a chat: join a channel, or pick a
   peer from the list.
4. A peer is verified before it is trusted: a QR code is scanned, and the same
   code can be shown from a sheet.
5. A chat carries text, mentions, voice notes, media, read receipts and delivery
   indicators; a channel can be password-protected.
6. Settings holds the nickname and an optional app lock (PIN plus biometrics).

## How FamilyMesh maps onto it

| zemzeme | FamilyMesh | State |
|---|---|---|
| Nickname, device-local | Display name on the setup screen's profile row | Implemented, local only |
| `Bluetooth` group of nearby peers | One row per authenticated device of the chosen family | Implemented |
| Geohash public channels | Not applicable: no location, no public channel, and no relay (ADR 0015) | Rejected |
| One **+** to start a chat | The **+** button opens invitations, where an invitation is created or stored | Implemented |
| Peer verification by QR | The inviter or owner fingerprint is compared out of band, then pinned (`FMAB1.`, `FMOT1.`) | Implemented, text instead of QR |
| Read receipts | Sealed delivery receipts, so `DELIVERED` means the peer stored the message (ADR 0024) | Implemented |
| Password-protected channel | Family space with an initial owner and pinned trust | Implemented differently |
| App lock | Not implemented | Open |

The flows to keep identical are the order, not the pixels: the home screen is
the conversation list, one tap opens a chat, one button starts a new one, and
nothing is trusted before a fingerprint has been compared.

## What is still missing for that flow

1. A name on each row. Every row currently shows the same family name and a
   device key, because neither the signed enrollment request nor the
   authenticated-device record carries a display name. The decision is
   [ADR 0032](architecture/decisions/0032-self-declared-display-name.md): a
   self-declared name inside the signed request, `FMER1.` version 2, a column in
   the pending and the authenticated tables (Room v14), and the name copied from
   the pending record at finalization. The code is not written yet.
2. A verification sheet from the chat header: the fingerprint, the codes to copy,
   and the peer's agreement key, instead of the settings screen.
3. An app lock, which needs `androidx.biometric` and an encrypted preference
   for the PIN hash.
4. Voice notes and media, which need file selection, chunking over the link
   frame, and a store for the chunks.
