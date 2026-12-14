# FamilyMesh

Private, decentralized, end-to-end encrypted family messaging for Android.

## Project status

Milestone 0 (native Android foundation) is implemented. Milestone 1 (domain,
device identity, and trusted enrollment foundations) is in progress. The
repository currently contains a local, manually transferred enrollment
prototype: device-key-signed requests, locally pinned initial-owner trust,
signed owner decisions, applicant-signed acceptance, and owner-side local
membership finalization.

Milestone 2 (secure messaging foundations) has its first implemented
increment under ADR 0015: a separate P-256 ECDH agreement key, HKDF-SHA-256
conversation-key derivation, AES-256-GCM pairwise content encryption, a
bounded `FMM1.` message envelope, and a bounded transport framing layer with
a loopback transport for tests.

ADR 0016 adds the local message store (Room v8: conversations, messages,
verified peer agreement keys) and the send/receive pipeline, so a sealed
message can be stored, offered to a transport, received, authenticated, and
shown to the message domain. The whole path is tested in-process between two
device identities.

This is **not** a production-ready messaging system. The Bluetooth LE and
Wi-Fi Direct links and the chat screen exist as code paths but have not been
verified on a device or emulator, there is no relay, no
cross-device membership synchronization, and no distributed revocation, and no
post-compromise recovery (there is no Diffie-Hellman ratchet).
Invitations can be created, signed, shared, and revoked on the issuing device;
another device can verify an invitation, confirm the inviter fingerprint out
of band, and store it locally, then carry a signed claim for its own
enrollment request. The owner's decision names the invitation that claim
verified (ADR 0037), and finalization refuses an acceptance whose decision
answers a different invitation than the request records. The owner or an admin
can remove an authenticated device from this installation, and the pinned owner
can propagate that removal to the remaining devices over an encrypted link.
Storing an invitation does not
enroll a device, a local removal does not revoke anything elsewhere, and a
device can also leave a family on its own without telling anyone. Recovery is
only the documented composition of those flows — remove the lost installation,
invite its replacement, approve it (ADR 0031) — so a lost installation's own
messages are gone and no key is escrowed. See the
[project status](PROJECT_STATUS.md), [handover](HANDOVER.md), and
[roadmap](docs/roadmap.md).

## Platform and stack

- Minimum OS: Android 12 (API 31)
- Kotlin + Jetpack Compose
- Gradle Kotlin DSL and Version Catalog
- Modular structure: `app`, `core:common`, `core:storage`,
  `core:designsystem`, `core:identity`, `core:crypto`, `core:transport`,
  `core:messaging`
- Koin for dependency injection
- Preferences DataStore for small settings
- Room for local family, trust, enrollment, authenticated-device,
  conversation, message, peer agreement-key, and invitation records
- JDK 17 toolchain

## Build

The Gradle Wrapper is included and pins Gradle 8.13, so a separate Gradle
installation is not needed. The wrapper scripts are stored without the
executable bit, so run them through `bash`:

```bash
bash ./gradlew testDebugUnitTest
bash ./gradlew assembleDebug
```

GitHub Actions runs both commands through the wrapper on Ubuntu with JDK 17.
Successful runs publish the `familymesh-debug-apk` artifact for seven days.

## Localization

Every screen reads its text from `app/src/main/res/values/strings.xml` (Persian,
the default) and `app/src/main/res/values-en/strings.xml` (English), so no screen
holds its text inline. The language is a choice in the app
(`AppearanceSettings`): the welcome screen offers Persian and English once, and
the setup list's appearance section switches them at any time. The switch wraps
the context in the chosen locale, so every screen re-reads its resources and
the layout mirrors without restarting the app.

## Fonts

- **Vazirmatn** for every text style (SIL Open Font License), in
  `core/designsystem/src/main/res/font/`.
- **Font Awesome 6 Free Solid** for every icon, shipped as a font so an icon is
  one glyph instead of an extra dependency (CC BY 4.0,
  <https://fontawesome.com/license/free>). `MeshIcons` in the design system
  names the code points the app draws, and `FontAwesomeSolid` is the family they
  are rendered in.

## Theme

The app follows Telegram's palette in both directions: a white list and blue
accents in light mode, and a blue-grey dark mode (background `#1A2533`, list and
bar `#22303E`, incoming bubble `#26343F`, outgoing bubble `#2B5278`) instead of
a black one. The mode is the user's choice, kept in the preferences store
(`AppearanceSettings`): light, dark, or the system's, picked on the welcome
screen and in setup, and the activity's theme follows it.
`FamilyMeshTheme` carries both schemes and the chat-only colors
(bubbles, composer, date chip, delivered check, online state) that Material does
not have.

## Notifications and the running mesh

The app keeps a foreground service
(`app/src/main/java/com/familymesh/app/mesh/MeshService.kt`) while it is open.
Once the Bluetooth permissions are granted, the service starts Bluetooth LE
through `MeshRuntime`, which is the only reader of the transport: it stores every
frame, sends the sealed receipt back, applies a `REKEY` or a removal notice, and
posts a message notification, so a message arrives with no chat screen open. A
chat screen that opens later reuses the radio the runtime already runs and
subscribes to its events rather than reading the wire itself, so each frame is
handled exactly once. The service keeps no Wi-Fi Direct radio of its own: that
path is still chosen from a chat, and the service holds the process so the radio
survives a locked screen. The queued-message retry runs every thirty seconds
while a radio runs.

## Neomorphism

The interactive surfaces are drawn in neomorphism
(`core/designsystem/.../Neumorphism.kt`): a control keeps the background
colour and gets its depth from two soft, offset shadows drawn with a blur — a
light one under the top-start edge and a dark one under the bottom-end edge —
so a conversation row, a bubble, the attach and send controls, the chat-list
action button, the app bar, the tab bar, the chat's own header and search
panel, the peer settings panels, the setup panels, and the lock gate look
pressed out of the page instead of floating above it. A pressed surface takes
the inset look: the same shadows turn inward and the edges sink, which is how
`NeuButton` answers a press instead of a Material ripple. The bottom tab bar
clears Android 15's gesture navigation bar (`navigationBarsPadding`), and the
lock gate, which is drawn outside the scaffold, clears the system bars itself. The accent actions are raised too: `NeuButton` in the design system is the
primary action of a screen (create the identity, create a family, run the
enrollment ceremony, finalize, set the PIN, enable a radio, start a chat,
create and store an invitation), and it keeps `LocalContentColor`, so its
label stays legible on the accent colour without any call site naming a
colour. A chat's empty-state settings action is the same slab.
It is a drawing style only: a control keeps its label, its TalkBack
description, and its touch target, and the pressed state does not replace a
click.

What stays Material, on purpose:

- text fields, because an input needs Material's cursor, selection, and error
  affordances;
- dialogs, menus, and the attach sheet, because a modal is drawn above the app
  rather than pressed out of it;
- outlined secondary actions (copy a code, verify a peer key, leave a family),
  which sit inside a raised panel and must not compete with its primary action.

## Accessibility

Every icon control is at least a 48 dp touch target, the invitation screen's
action buttons and the peer settings' choice rows are 48 dp rows, the app bar's
two controls carry a TalkBack description from the resources, a delivery mark is
announced as its state rather than as its glyph, and a choice row is a selectable
row with the radio role. The layouts use start/end throughout, so the platform
mirrors them. The review, with what is still unchecked and what a device session
must check, is in [docs/accessibility.md](docs/accessibility.md).

## Screens

The chat list, a chat, invitations, and setup share one app bar,
`ui/components/MeshTopBar.kt`: a title, an optional back action, and an optional
settings control. The app opens on the chat list of the chosen family, a chat
keeps the conversation in view, and every technical action stays behind the
chat's header menu. The setup list carries a back action that returns to the
chat list, so the gear on the chat list is not a one-way door. Screen changes
cross-fade with a small slide, the chat-list action button sits low, just above
the tab bar, and the tab bar's chips scale under the finger.

Setup is a settings list (`ui/setup/SetupSettingsScreen.kt`), not one long page,
and the everyday surface stays short: help, this device's profile, the lock,
and the language and theme choices sit up front, while the manual ceremony —
families and authenticated devices, device enrollment, owner decisions, the
finalization, and the privacy statements — folds behind one *Advanced* header
row that opens with an animated turn. Each row still opens its own screen. The
chat list can also be searched by peer key or last
message, and each row carries the time of its last message.

The peer settings screen opens with one sentence: choose the family and tap
the peer device, and the other cards are status and security. The two everyday
controls stay in view; the agreement-key cards and the recovery rotation are
folded under *Advanced*, so a conversation does not open onto six technical
cards.

The look follows Telegram and the flow follows
[zemzeme](https://github.com/whisperbit-labs/zemzeme-android), which solves the
same problem: the home screen is the conversation list, one tap opens a chat, one
button starts a new one, and nothing is trusted before a fingerprint has been
compared. The mapping, and what is still missing for it, is in
[docs/ux.md](docs/ux.md).

## Pairing by QR

The signed blocks that two phones trade — an invitation, an enrollment request
with its claim, an owner's decision, and the applicant's signed acceptance —
can be shown as a QR code and scanned by the other phone's camera
(`app/ui/qr/`): the QR carries the payload byte for
byte, so the signatures verify exactly as they do on the text path, which stays
available as the fallback. Every scan only fills its field; the inspect, sign,
and finalize buttons still run the signature and trust checks, so a scan alone
records nothing. Scanning uses the back camera through CameraX with
ZXing reading the frames, behind the camera permission the scanner asks for
itself. A round trip — encode, draw, re-read from the picture — is proven with
Persian text in `QrCodecTest`.

## Security notes

Cleartext traffic and Android automatic backup are disabled by default.
Device signing keys are generated in Android Keystore using P-256 ECDSA and
SHA-256. The current enrollment exchange uses bounded, versioned,
length-prefixed application payloads and manual text transfer; it is not yet
the proposed interoperable COSE wire format. Protocol review is still
required for canonical encoding, key identifiers, signature representation,
replay protection, trust ceremony, revocation, and recovery. A concrete but
unapproved COSE v2 proposal is recorded in
[ADR 0003](docs/architecture/decisions/0003-cose-v2-enrollment-profile-draft.md).

All enrollment state described here is local to an individual installation.
It must not be interpreted as cross-device authorization. Authorization now
resolves from this installation's pinned owner and finalized devices only, so
it is a device-local view: a removal or role change made elsewhere is not
visible here.

Message content is encrypted pairwise with a P-256 ECDH agreement key,
HKDF-SHA-256, and AES-256-GCM as recorded in [ADR
0015](docs/architecture/decisions/0015-messaging-crypto-and-transport-decisions.md).
The app seals and opens messages through a symmetric ratchet with persisted
per-direction chains, so a used message key cannot be recomputed: forward
secrecy holds for sent messages once the chain state is deleted. There is no
Diffie-Hellman ratchet yet, so a compromised device stays compromised until
new keys are established. A removal does rotate the pairwise keys now (ADR
0035): the remaining devices run a two-phase rotation — prepare a new
agreement key, announce its signed binding in a `REKEY` message sealed with
the pair it replaces, then commit and reset every ratchet chain — and a peer
that misses the announcement falls out of sync until its pair is
re-established out of band. Post-compromise recovery (ADR 0036) reuses the
same machinery on demand: *Rotate my keys* in a chat's settings runs the
two-phase rotation and announces it, and the user runs it **on both
devices** — after both commit, every pair sits on ECDH(new, new), which no
leaked old key material exposes. It is a deliberate recovery without
re-enrollment, not an automatic ratchet. Rotation alternates between two
stable Keystore slots (ADR 0036 correction): a prepared key only ever
overwrites the inactive slot, so repeated rotations — a removal followed by a
recovery, or two recoveries — keep the active key until the commit of the
next one. A local message store, a send/receive pipeline, sealed
delivery receipts, sealed read receipts, and a background retry pass for
queued messages exist, so `DELIVERED` means the peer stored the message and
`READ` means the peer opened the conversation after it was sent (the
watermark is the peer's word over the pairwise key; a person is never
provably involved). Opening a chat also marks its incoming messages read
locally, so the chat list counts only what was not yet seen. Bluetooth LE and Wi-Fi Direct
links implement the transport contract over the same bounded link frame, but
neither path has run between two devices yet, and no message has been
exchanged over a radio link. The step-by-step two-device checklist for the
first real radio exchange lives in
[docs/verification.md](docs/verification.md).

Photos and files ride the same envelope as text (ADR 0034): a `FMAK1.`
record inside the sealed message body, capped at 48 KiB, with images
downscaled to a 1,024-pixel edge and re-compressed on the sending device.
The envelope bounds grew to match (64 KiB AEAD plaintext, 96 KiB payload,
120,000-character body); a plain text send keeps its 2,000-character bound.
The message row stores only the attachment metadata; the bytes stay in the
body until a bubble renders them. Voice notes are recorded as AMR-NB, capped
at 30 seconds, and play from a play/pause row in their bubble.

The family group conversation sends one sealed envelope to every enrolled
member of the family (the pairwise scheme unchanged), merges every pairwise
conversation of that family into one view, and names the sender of each
incoming bubble from the authenticated-device list; the queued retry
flushes the whole family. Its fan-out is proven on three linked identities
in `GroupFanoutTest`.

## Help, onboarding, and the lock

A fresh install opens the **Welcome** screen first — what the app is, and the
two choices made before anything else: the language (Persian or English) and
the theme (system, light, or dark) — then the **guided first run** when no
family exists anywhere: your name, create a family or join with an invitation,
the owner decision in plain words, and the first invitation shown as text and
QR, one screen at a time, with **Help and about** one tap away and never in
the way. The setup list
carries the help screen as its first row, and its appearance section holds the
language and theme choices again.

The app lock opens with the enrolled fingerprint when the user turns
biometric unlock on (`androidx.biometric`; the activity hosts the prompt),
with the PIN always kept as the fallback, and the lock re-arms every time
the app leaves the foreground.

See [Architecture](docs/architecture/overview.md),
[Device identity and trust](docs/architecture/device-identity-and-trust.md),
[Membership](docs/architecture/membership-and-invitations.md),
[Messaging](docs/architecture/messaging.md), and
[Roadmap](docs/roadmap.md).
