# Accessibility review

This is a code review of what the screens declare to Android, not a screen-reader
session: the app has not been run on a device or with TalkBack. Each item says
what was true before, what is true now, and what still needs a device.

## Touch targets

Material asks for a 48 dp target. These were smaller and are now 48 dp:

- The app bar's back and settings controls: 44 → **48 dp**
  (`ui/components/MeshTopBar.kt`).
- The chat header's back and menu controls: 40 → **48 dp**
  (`ui/messaging/FamilyMeshChatScreen.kt`).
- The composer's attach control: 40 → **48 dp**, and its send control:
  46 → **48 dp**.
- The invitation screen's buttons (create, copy the invitation, inspect,
  confirm and store, create the claim, delete, copy the claim, revoke, and the
  family, role and lifetime choices): a text-height `OutlinedButton` → **48 dp**
  (`ui/invitations/FamilyMeshInvitationsScreen.kt`).
- The peer settings' choice rows (a family, a device): a text row inside a
  card → a **48 dp** row (`ui/messaging/FamilyMeshChatScreen.kt`).

Already at or above the minimum:

- A conversation row is one full-width target (about 72 dp tall).
- The chat list's action button is 56 dp; the avatar is 52 dp.
- A setup row is one full-width target (about 56 dp tall).
- The lock screen's unlock and fingerprint controls are full-width rows.

Not measured: the setup screens' and peer settings' Material buttons, which keep
Material 3's own height. Material 3 draws its buttons inside a 48 dp interactive
size, and that is trusted here rather than measured on a device.

## Labels and state

- An icon that is drawn from a font reads its glyph to a screen reader
  (`‹` or `⚙`). The app bar sets a `contentDescription` from the resources
  (`back`, `settings`) with `Modifier.semantics`, so those two are announced
  as words; a glyph any screen builds locally still needs the same treatment.
- A delivery mark is a glyph inside its bubble, but it now carries a state
  description from the resources ("queued", "sent", "delivered", "failed"), so a
  screen reader reads the state instead of the check character, in a bubble and
  in a conversation row.
- The chat screen's empty state and status lines are text, so they are read
  normally.
- The composer's placeholder is a string resource, so its purpose is read.
- A peer settings choice row is a `selectable` row with `Role.RadioButton`, so
  a screen reader announces it as a radio button and says whether it is the
  chosen family or device, instead of reading it as plain text.

## Contrast

- The dark scheme keeps its text at `#F1F5F9` on `#1A2533` (about 15:1) and
  its secondary text at `#A2B2C0` (about 7:1). Both pass AA for body text.
- The neomorphic shadow is decoration only, so contrast does not depend on it;
  the control's surface keeps the page colour, and its label keeps the scheme's
  colour. What is unverified is whether the two tinted shadows are visible
  enough on a real panel to show the depth at all — that is the first thing to
  look at on a device.

## Direction and language

- `supportsRtl="true"` is declared, the Persian strings are the default, and
  every layout uses start/end and `Arrangement.Start/End` rather than left/right,
  so the mirroring is the platform's. No screen has been looked at in an English
  (left-to-right) layout.
- Numbers are Persian digits in text but ASCII in codes; a screen reader reads
  both, and the codes are meant to be copied rather than read aloud.

## What a device session must check

1. TalkBack reads the app bar's two controls as "back" and "settings".
2. A conversation row reads the family name, the peer name, the last message,
   its time, and the delivery mark in one swipe.
3. A bubble reads the sender, the body or the attachment, the time, and the
   delivery mark.
4. Dynamic type at 200% does not clip the composer's send control or a bubble's
   time.
5. An English (left-to-right) layout mirrors the rows and keeps the arrows
   pointing outwards.
6. A peer settings choice row is read as a radio button, and the chosen family
   or device is the one announced as selected.
7. The app bar keeps its title's contrast now that it is a raised panel: the
   panel takes the surface colour and the page colour stays around it, so the
   title is read against the same colour it was read against before.
