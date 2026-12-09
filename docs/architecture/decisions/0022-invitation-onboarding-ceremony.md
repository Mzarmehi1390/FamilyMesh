# ADR 0022 — Invitation onboarding ceremony

- Status: **Accepted by the project owner** (2026-12-09)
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

Implemented:

- `FMIV1.` carries the inviter's signing public key; the codec, the signer,
  and the tests changed together.
- `FamilyInvitationVerifier.verifySelfConsistent` checks that the embedded
  key matches the claimed device key ID and that the signature holds, using
  only the text. `FamilyInvitationVerifier.verify` additionally requires the
  embedded key to equal a key the caller already trusts.
- `InvitationAcceptanceService` accepts a text without a trusted key only
  when it reports `requiresFingerprintConfirmation`, and it exposes the
  fingerprint for the out-of-band comparison.
- The invitation screen shows the inviter's key fingerprint when it creates
  an invitation.

Still missing:

- An invitation reference in the enrollment request and in the owner
  decision. That part touches the reviewed enrollment protocol and must not be
  invented locally.
- No distributed revocation, key rotation, ownership transfer, or recovery is
  implied.

Added after the first onboarding pass:

- Room version 10 adds `received_invitations`, keyed by family and invitation,
  with no foreign key to `family_spaces`, because the invitee has no family row.
- `InvitationOnboardingService` inspects a text, requires the typed
  fingerprint to match the signing key, and only then stores the record. A
  different record for the same invitation is a conflict.
- The invitations screen can inspect a pasted text, shows the family, role,
  and fingerprint, and stores it after confirmation; stored records can be
  deleted.
- `SignedInvitationClaim` (`FMRC1.`) carries the exact invitation text, the
  request, and the applicant, signed by the applicant, so the owner can check
  who invited the request without changing the enrollment request payload.
- `InvitationClaimVerifier` requires the exact pending request, its family and
  applicant, the invited role equal to the requested role, a valid window, and
  the applicant signature; `InvitationClaimAcceptanceService` then resolves
  the inviter through `FamilyAuthorizationService` with
  `CREATE_INVITATION`.
- Still missing: the UI that issues a claim with a request, and any change to
  the owner decision payload. The decision remains the grant.
