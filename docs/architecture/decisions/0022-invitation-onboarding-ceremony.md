# ADR 0022 — Invitation onboarding ceremony

- Status: **Proposed** (owner decision pending; no runtime change yet)
- Related: ADR 0019 (invitation lifecycle), ADR 0020 (signed invitation
  text), ADR 0018 (device-local resolution), ADR 0005/0003 (enrollment
  protocol).

## Context

A device that wants to join a family has none of that family's records: no
pinned owner, no authenticated device, no trusted signing key. ADR 0020's
`FMIV1.` text is signed by the inviter, but the invitee cannot verify that
signature, because verification needs exactly the key the invitee does not
have. The invitation therefore cannot be trusted on the strength of the text
alone.

## Proposal

### P1 — The text carries the inviter's signing public key

The invitation envelope adds the inviter's P-256 signing public key next to
the signature. The receiver accepts the pair only when:

1. the fingerprint of that key, computed with the existing
   `DeviceKeyFingerprint`, equals the invitation's `inviterDeviceKeyId`; and
2. the signature verifies under that key over the invitation fields.

This binds the claimed device key ID to the key that actually signed, and it
stops a text that pairs one key with another device's identifier. The text
still needs an external trust decision: see P2.

### P2 — The invitee confirms the fingerprint out of band

Before anything is stored, the invitee must see the inviter's key
fingerprint and compare it with the inviter through a channel they already
trust, exactly as the initial-owner bundle ceremony requires. Until that
confirmation happens the invitation stays unverified and cannot start an
enrollment request.

### P3 — A verified invitation is stored as a received record

A confirmed invitation is persisted with the inviter key ID, the key
fingerprint, the family, the proposed role, the validity window, and the
confirmation time. It is a local record of what the invitee accepted, not
membership, and it must be deletable.

### P4 — The enrollment request references the invitation

The applicant's signed enrollment request names the invitation ID and the
family. The owner verifies the invitation against its own records at
decision time: it must exist, belong to that family, be pending or already
redeemed by this applicant, and be within its window. The invitation never
replaces the owner decision; it narrows who may ask.

### P5 — Authority is checked where authority exists

The invitee cannot check the inviter's authority, so it does not claim to.
The owner checks `CREATE_INVITATION` for the inviter when it decides, and
refuses a request whose invitation came from a device without authority.

## Consequences if accepted

- `FMIV1.` gains one field (inviter public key) and a fingerprint check; the
  codec, tests, and the invitation screen change together.
- Room gains a received-invitation table (schema v10) with a confirmation
  flag, its migration, and an instrumentation test.
- The enrollment request and owner decision gain an invitation reference,
  which touches the reviewed enrollment protocol and must not be invented
  locally.
- No distributed revocation, key rotation, ownership transfer, or recovery is
  implied.
