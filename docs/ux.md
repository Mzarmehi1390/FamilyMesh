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

1. **Per-chat controls.** No pin, mute, or unread mark on a row.
2. **Group controls.** The family group sends and merges; it does not add,
   remove, or rename from its own view — removal lives in the peer settings.
3. **Two devices.** Every flow above has been compiled and unit tested, and none
   of it has run between two phones; that checklist is
   [verification.md](verification.md).

The ease pass is otherwise delivered: the chat is alive (an unread count, the
peer's read state as sealed receipts, and reply with a rendered quote), the
pairing rides QR instead of copied text, the setup list folds its ceremony
behind *Advanced*, the header sheet carries the radio on its surface — verify
the peer by tapping the header, search from the header's magnifier, and start
the radio without ever opening the technical settings — and the guided first
run is the welcome's sequel: name, family, owner, first invitation, one screen
at a time, help one tap away. The remaining checks are the two-device
checklist in [verification.md](verification.md).

Pairing has since become one guided ceremony of its own
([PairingScreen](../app/src/main/java/com/familymesh/app/ui/pairing/PairingScreen.kt)):
the user picks a role once — *I made this family* or *I have an invitation* —
and then every step is one scan or one button. The applicant's request and its
invitation claim travel inside a single `FMJOIN1.` join code
([PairingBundleCodec](../core/crypto/src/main/java/com/familymesh/core/crypto/PairingBundleCodec.kt)),
so the owner device scans once instead of receiving two artifacts by hand.
The artifacts are the same signed texts as before; only the hand relay is gone.
The screens still exist under *Advanced* for anyone who wants to see the
pieces.

A chat is searchable now: the magnifier in a chat's header opens a field that
keeps the messages whose text — or whose attachment's file name — contains the
query, with a count next to it and the newest match in view.

Long-pressing a bubble offers deleting it on this device. That is a local view
change, not a recall: the peer keeps its own copy, nothing is sent, and the
message ID stays spent, so a replayed envelope cannot bring the row back.

## The ease pass

The user's verdict after use: zemzeme is much easier to live with, and
FamilyMesh was meant to be easier still. The honest gap is not the look — it is
how many screens, menus, and manual transfers the daily path crosses. The
commitments, in the order they will land:

1. **The daily surface shrinks to three things**: the chat list, one chat, and
   the **+** button. The setup list keeps only what a person touches — the
   profile name, the lock, language and theme, and help — and every technical
   row (families, enrollment, owner decisions, finalization, the device
   profile, privacy) folds under one *Advanced* section. Those screens stay;
   they stop being the first thing a user sees.
2. **Pairing becomes a scan, not a copy-paste relay.** The invitation, the
   claim, and the decision currently travel as long text blocks between
   screens and between phones. A QR code for each exchange turns the ceremony
   into "show this code, the other phone scans it" — the same shape as
   zemzeme's QR verification, twice over. This needs the camera permission and
   a small QR library; the signed-text path stays as the fallback.
3. **The conversation feels alive**: an unread count and a read state
   ([ADR 0024](architecture/decisions/0024-sealed-delivery-receipts.md)
   extension), and reply on a long-press, so answering a message is one tap,
   not a search for the text to quote.
4. **The header menu shrinks.** The chat's technical actions keep their menu;
   the everyday ones (verify the peer, search, the radio) move to the surface
   of the sheet the header opens.
5. **First run becomes one guided path**: name yourself, create or join the
   family, and the first invitation — one screen at a time, no jargon, with
   the help screen reachable but never mandatory.

The look does not change in this pass: the neomorphic Telegram palette stays;
what changes is how few taps a person needs to reach a chat.
