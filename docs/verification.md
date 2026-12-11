# Two-device verification guide

This is the checklist the project has never been able to run: every code
path here is compiled and unit tested on the JVM, but **no message has ever
crossed a real radio link**, and no screen has been seen on a device. Work
through it with two Android 12+ phones and write the outcome of each phase
into `WORK_LOG.md`.

## What you need

- Two Android phones (API 31+), side by side, Bluetooth and location on.
- The debug APK from a green CI run (`familymesh-debug-apk` artifact) or
  `bash ./gradlew assembleDebug` output at `app/build/outputs/apk/debug/`.
- A way to move text between the phones for the manual enrollment ceremony
  (a notes app, QR of a text, or copy-paste through any channel you accept
  as out-of-band).

Install the same APK on both. Everything below runs inside the app; the
ceremonies are manual by design (ADR 0019/0022).

## Phase 0 — Identity and lock

1. Open the app on device A. Grant the notification permission.
2. In Setup → *This device*, create the device identity. Note the key
   fingerprint shown.
3. Setup → *App lock*: set a 6-digit PIN, close and reopen the app — the
   lock gate must appear; the PIN unlocks it.
4. Expected: the lock screen appears before any tab; a wrong PIN is
   refused; removing the lock works from the settings row.
5. Repeat 1–2 on device B (identity only; the lock is optional there).

## Phase 1 — Owner bootstrap (device A)

1. Setup → *Families*: create a family (e.g. "Test family").
2. Setup → *Owner*: establish and pin the initial owner for that family on
   this device.
3. Expected: the owner row shows this device's key as the pinned owner and
   the pin survives an app restart.

## Phase 2 — Enrollment ceremony (A owns, B applies)

1. Device B, Setup → *Enrollment*: create the enrollment request with a
   display name. Copy the `FMER1.` text.
2. Move the text to device A. Setup → *Owner*: review the pending request
   (name and fingerprint), issue the approval decision, copy the `FMOD1.`
   text back to B.
3. Device B: paste the decision, accept it (`FMJA1.`), then finalize.
4. Expected on A: the device appears in *authenticated devices*. On B: the
   family is visible and B's device row shows the same fingerprint.
5. Negative check (optional): an edited decision text must be refused by
   B's acceptance step.

## Phase 3 — Invitation path

1. Device A: create an invitation (`FMIV1.`), share the text to B.
2. Device B: verify it against the inviter fingerprint shown in the
   invitation screen, confirm out of band, store it, then send the claim
   (`FMRC1.`) with B's enrollment request and repeat Phase 2.
3. Expected: B ends authenticated through the invitation path, and a
   revoked invitation is refused on B.

## Phase 4 — The radio link

1. Both devices: open the chat with each other (chat list rows carry the
   peer's display name), open the header menu → *Enable Bluetooth*. Grant
   the three Bluetooth permissions.
2. Device B sends a text message. Expected on A: the message appears in the
   bubble with a time, and the ✓✓ mark appears on B's bubble after A stores
   it (DELIVERED).
3. Close the app on A (screen off is enough while the service runs). B
   sends another message. Expected: a notification on A, and the message in
   the list when A reopens.
4. Send enough text to exceed a few hundred bytes — the envelope crosses
   multiple link frames; the message must still arrive intact.
5. Optional Wi-Fi Direct pass: repeat with *Enable Wi-Fi Direct* on both.

## Phase 5 — Attachments

1. Send a camera photo (expect downscaling to a 1,024-px edge) and a small
   file. Expected: the image renders in A's bubble, the file shows a named
   row; both arrive with ✓✓.
2. Pick a file larger than 48 KiB. Expected: A shows the size-limit error,
   nothing is stored.
3. Hold the attach dialog → *Voice message*, grant microphone, record ~10
   seconds, press send. Expected: the play row appears in B's bubble and
   plays.
4. Send a text message while B is unreachable (Bluetooth off on B).
   Expected: QUEUED (clock mark); re-enable B, use the queued row's retry,
   expect ✓✓.

## Phase 6 — Removal and key rotation

1. Device A (owner): remove B in the peer settings of their chat.
2. Expected on A: the removal propagates (`chat_removed_propagated`), A's
   own key rotates and its new binding is announced; A's conversation with
   B is gone.
3. Device B (if it receives the notice): the device record, conversation,
   and keys are dropped locally.
4. Re-enroll B (Phase 2 again). Expected: a fresh pairwise conversation;
   the old messages do not return.
5. Out-of-sync check: with B offline, have A rotate (remove a third device
   or trigger another removal), then bring B back without re-enrolling —
   messages between A and B must be refused rather than silently accepted,
   and the pair must be re-established out of band (key screen) or by
   re-invitation.

## Phase 7 — Self-leave

1. Device B: peer settings → leave, confirm with the family name.
2. Expected: B's local family data is gone; A keeps its records (this is a
   device-local view, not a distributed leave — A still lists B until A
   removes it).

## Recording the outcome

For every phase, write into `WORK_LOG.md` under a two-device entry: date,
device models, APK commit, what passed, what failed, and the exact error
string or screen. Anything that fails belongs in an issue or a new ADR
before code changes.

## Explicitly not covered by this guide

- Cross-device membership synchronization and distributed revocation — not
  implemented.
- Post-compromise recovery with a Diffie-Hellman ratchet — the removal
  rotation (ADR 0035) is the implemented containment, not a DH ratchet.
- Release signing, Play-store distribution, and instrumentation coverage —
  separate work items.
