# ADR 0020 — Signed invitation text

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0019 (invitation lifecycle), ADR 0018 (device-local
  membership resolution), ADR 0015 (message envelopes).

## Context

ADR 0019 gave invitations a lifecycle and a local store, but an invitation
still had no transferable form. A bare bearer string with a family ID and a
role would let anyone fabricate an offer for any family, and a receiver could
not tell which device offered it.

## Decisions

### D1 — The inviting device signs the invitation

`SignedFamilyInvitation` covers the invitation ID, the family space, the
proposed role, the creation time, the expiry, and the inviter device key ID.
The signature is produced by the existing P-256 device signing key with
`SHA256withECDSA`, using the same domain separation and bounded encoding as
the rest of the protocol family.

### D2 — The receiver verifies against a trusted device record

`FamilyInvitationVerifier` needs the inviter's signing public key. The caller
must obtain it from a record it already trusts: the pinned initial owner or a
finalized authenticated device, resolved through
`LocalAuthenticatedMembershipResolver`. The verifier itself proves only which
device key signed the offer. It does not prove that the device is a current
member or that it may invite.

### D3 — Authority is a separate check

Before acting on a verified invitation, the caller must ask
`FamilyAuthorizationService` for `CREATE_INVITATION` for that device. A
verified signature from a device without authority is a refused invitation,
not an authorized one.

### D4 — The text is bounded, canonical, and unencrypted

`SignedFamilyInvitationTextCodec` uses the `FMIV1.` prefix, canonical
unpadded Base64URL, fixed field order, and strict length bounds, matching
`FMER1.`, `FMOD1.`, `FMJA1.`, `FMAB1.`, and `FMM1.`. It rejects padding,
another prefix or version, unknown roles, truncation, and trailing bytes. The
text is not encrypted: it is a bearer offer, and the UI must say so.

### D5 — Expiry stays a use-time decision

The signed expiry is inside the signature, and redemption still applies
`InvitationLifecyclePolicy` against the local clock. A modified expiry breaks
the signature; a stale clock refuses earlier, never later.

## Consequences

- Implemented: `SignedFamilyInvitation`, `FamilyInvitationSigner`,
  `FamilyInvitationVerifier`, and `SignedFamilyInvitationTextCodec`, with
  tests for signature verification, a changed window, another signing key, a
  malformed key, the text round trip, and padded or truncated text.
- Not implemented: invitation creation UI, redemption screen, the
  enrollment-request hand-off, and a QR or copy surface.
- Still absent: device removal, revocation propagation, ownership transfer,
  recovery, and any claim that a verified invitation implies current
  membership.
