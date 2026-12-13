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

## What the flow has, and what it does not

These four were the open items of this document and are implemented now:

1. A name on each row. A conversation row and the chat header show the name
   the applicant signed with its request
   ([ADR 0032](architecture/decisions/0032-self-declared-display-name.md)); the
   short device key stays under it, and rows recorded before Room v14 fall back
   to the family name. The name is unverified text, so it is shown with the key,
   not instead of it.
2. Tapping the chat header opens a sheet with the peer's name, its device key,
   and the fingerprint to compare out of band; it hands over to the settings,
   where the peer key is pasted, checked, and stored. The sheet itself pins
   nothing.
3. An app lock ([ADR 0033](architecture/decisions/0033-device-local-app-lock.md)):
   a 6 to 12 digit PIN, stretched with PBKDF2-HMAC-SHA256 over a random salt,
   of which only the hash is stored; the gate is shown when the process starts,
   it re-arms when the app leaves the foreground, biometric unlock runs through
   `androidx.biometric` with the PIN always as the fallback, and there is no
   recovery.
4. Voice notes and media ([ADR 0034](architecture/decisions/0034-attachment-records.md)):
   a camera photo or a file is sealed into the same envelope as text, images are
   downscaled and re-compressed, and a voice note records as AMR-NB and plays
   from its bubble.

Still missing for a Telegram-like flow, in the order they matter:

1. **A read state.** `DELIVERED` means the peer stored the message (ADR 0024);
   nothing reports that a message was opened, so a row cannot show an unread
   count.
2. **Replying and forwarding.** A bubble offers copy, a local delete, and the
   attachment, nothing else.
3. **Per-chat controls.** No pin, mute, or unread mark on a row.
4. **Group controls.** The family group sends and merges; it does not add,
   remove, or rename from its own view — removal lives in the peer settings.
5. **Two devices.** Every flow above has been compiled and unit tested, and none
   of it has run between two phones; that checklist is
   [verification.md](verification.md).

A chat is searchable now: the magnifier in a chat's header opens a field that
keeps the messages whose text — or whose attachment's file name — contains the
query, with a count next to it and the newest match in view.

Long-pressing a bubble offers deleting it on this device. That is a local view
change, not a recall: the peer keeps its own copy, nothing is sent, and the
message ID stays spent, so a replayed envelope cannot bring the row back.
