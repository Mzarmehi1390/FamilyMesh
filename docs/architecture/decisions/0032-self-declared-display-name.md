# ADR 0032 — A self-declared display name inside the signed request

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0015 (pairwise messaging), ADR 0019/0020/0022 (invitations and
  onboarding), ADR 0026 (claim carriage), ADR 0029 (owner decision ledger),
  ADR 0031 (recovery), `docs/ux.md` (the zemzeme flow)

## Context

The conversation list has one row per authenticated device and every row shows
the family name, because nothing in the enrollment flow carries a name for the
device that joined. A messenger whose rows all read the same word cannot be
scanned, and the reference flow in `docs/ux.md` (zemzeme) names each peer.

There is no person record and this project does not want one: the identity model
is a device key (ADR 0018), and the only name the app already holds is the
local display name an installation gives itself on the setup screen.

A name that travels outside the signature could be rewritten in transit, so a name
that is shown must be covered by the signature that the owner approves.

## Decision

1. **The name is a field of the signed enrollment request.** The applicant's
   display name is authenticated by the same device-key signature as the key
   identifier, the family, the role, and the window.
2. **`FMER1.` moves to version 2.** The envelope carries a bounded UTF-8 field
   of 1 to 40 characters after the requested role; the version int becomes 2 and
   a version-1 code is refused with the existing refusal. No version-1 code is
   migrated: this repository has never been deployed, and its own fixtures are
   the only codes in existence.
3. **The name is self-declared, and nothing more.** It is what the applicant
   chose to write; it proves no person, is not unique, and can be duplicated by
   two devices. The app states this where the name is entered and in
   `docs/ux.md`. Trust stays the pinned fingerprint (ADR 0022) and the owner's
   recorded decision (ADR 0029).
4. **The owner approves the exact name.** The pending request stores the name it
   received (Room v14, `pending_enrollment_requests.display_name`), and
   finalization copies the name from that pending record into the authenticated
   device (`authenticated_devices.display_name`) — never from the acceptance, so
   the name the owner approved is the name that is kept.
5. **The UI shows the name with the key, not instead of it.** A conversation row
   and the chat header show the name, with the short device key under it. Rows
   recorded before v14 have no name and fall back to the family name.

## What this explicitly does not do

- **No person identity and no address book**: the name is not an account, not a
  contact, and does not resolve to a person.
- **No rename flow**: changing a stored name needs a signed rename artifact that
  does not exist; a rename is a new enrollment decision, not a text edit.
- **No name in the invitation**: the inviter's name is not shared with the
  applicant, so the applicant still confirms the fingerprint out of band
  (ADR 0022).
- **No profile photo, status, or presence broadcast**: only the string.

## Consequences

- `DeviceEnrollmentRequest`, `SignedDeviceEnrollmentRequest`,
  `EnrollmentProofTextCodec`, the signer and acceptance services, the two Room
  tables with a `13 → 14` migration and its fixtures, the setup screen that
  builds the request, and the chat list and chat header all change together.
- The codec test gains a version-2 round trip and a refusal of a version-1 code;
  the migration test runs from every start version to 14.
- The roadmap item "show a peer's display name" is implemented by this decision;
  the app still says that the name is unverified text.
