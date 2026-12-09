# ADR 0028 — Local self-leave

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0021 (authorized local removal), ADR 0027 (removal notice),
  ADR 0018 (device-local resolution), ADR 0012/0016 (Room versions).

## Context

A device could be removed by the owner, and the owner could propagate that
removal (ADR 0027), but a device had no way to leave a family on its own. It
kept the family row, its member list, the pinned owner, its conversations,
keys, and chains forever, even after the user wanted nothing to do with that
family.

## Decisions

### D1 — Leaving is a local deletion, confirmed by name

`FamilyLeaveService.leave(familySpaceId, confirmedFamilyName)` requires the
typed name to equal the family's name before it deletes anything, so a stray
tap cannot drop a family's history. A blank ID, an unknown family, and a
mismatched name each return their own typed result and change nothing.

### D2 — The family row is the root of the deletion

Deleting `family_spaces` is what removes the device's own view of the family:
members, authenticated devices, pending requests, decisions, owner trust,
invitations, conversations, messages, peer agreement keys, and ratchet chains
all cascade from it in Room.

Two records deliberately do not cascade and are dropped explicitly:

- `trusted_initial_owners`, because that table has no foreign key (ADR
  0012 behaviour); `InitialOwnerPinRepository.deleteTrustedOwner` removes it,
  so a family that is joined again can be pinned again.
- `received_invitations`, because the invitee has no family row when it
  accepts one (ADR 0022); `FamilyLeaveService` deletes the accepted
  invitations that name that family.

`FamilySpaceRepository` gained `deleteFamilySpace`, implemented by the Room
repository as one row deletion.

### D3 — A partial cleanup is reported, not hidden

The family deletion happens first. If it succeeds and one of the two explicit
cleanups fails, the result is `Left(familySpaceId, fullyCleanedUp = false)`
rather than `Unavailable`, because the departure itself did happen; the screen
says that part of the local records could not be removed.

### D4 — Leaving says nothing to anyone else

This is not a removal notice (ADR 0027) and not a revocation: no other device
is told, this device keeps its own signing identity, and the family's devices
still resolve this device from their own records until the owner removes it and
propagates that removal. The screen states this next to the action.

## Consequences

- No schema change and no migration: one new DAO query, two repository
  methods, one service, and one screen section.
- `FamilyLeaveServiceTest` covers a full leave (family, pin, and its received
  invitation), a mismatched name, an unknown family, a partial cleanup, and a
  refused deletion.
- Not implemented and not claimed: informing other devices, deleting data they
  hold, transferring ownership, or a recovery path for a device that leaves by
  mistake.
