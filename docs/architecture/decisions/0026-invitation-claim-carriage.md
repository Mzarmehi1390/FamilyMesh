# ADR 0026 — Carrying an invitation claim end to end

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0022 (invitation onboarding ceremony), ADR 0020 (signed
  invitation text), ADR 0019 (invitation lifecycle), ADR 0018 (device-local
  resolution), ADR 0016 (message store and Room versions).

## Context

ADR 0022 introduced the applicant-signed `FMRC1.` claim and the owner-side
check for it, but the claim could not be produced or consumed by an app:

1. The applicant had nowhere to keep the invitation text it confirmed, so it
   could not present the invitation it accepted.
2. The owner had no copy of the applicant's signing key: the enrollment proof
   carries it, but `pending_enrollment_requests` stores only the device key ID.
   Verifying the claim therefore needed the owner to hold the applicant's key
   out of band, which the app never did.

## Decisions

### D1 — The confirmed invitation keeps the exact signed text

Room v12 adds `received_invitations.invitationText`, nullable. The text is the
exact `FMIV1.` envelope the invitee verified and confirmed, so a claim carries
the invitation the applicant actually accepted instead of one re-typed later.

The column is nullable on purpose. A row written before v12 has no text to
re-present; `InvitationClaimIssuanceService` answers `InvitationTextMissing`
for such a row and the user confirms the invitation again. No backfill is
invented, and no row is silently upgraded to a text it never had.

### D2 — The claim carries the applicant's signing public key

`FMRC1.` adds the applicant's P-256 signing public key next to the invitation
text, following the same pattern ADR 0022 used for the inviter:

1. the fingerprint of that key must equal the claim's `applicantDeviceKeyId`;
2. that ID must equal the pending request's device key ID; and
3. the signature must verify under that key over every claim field, including
   the invitation text.

So the owner verifies a claim from its own pending request alone, without
holding the applicant's key beforehand. A caller that already learned the key
out of band can pin it (`trustedApplicantSigningPublicKeyBytes`), and the
check then fails closed on a different key.

The envelope bounds grew with the key: payload 8192 bytes, text 20000
characters. `FMRC1.` version 1 was never published, so the field is part of
version 1 rather than a second version; COSE remains deferred as ADR 0015
records.

### D3 — Issuance is driven by the stored record, not by pasted text

`InvitationClaimIssuanceService` takes the family and invitation ID, finds the
confirmed record, decodes and self-verifies its stored text, requires the text
to match the record field by field, requires the invitation to be inside its
window now, and only then signs. A claim cannot be built for an invitation this
device never confirmed, and a replaced or edited text is refused rather than
signed.

### D4 — The app carries the claim in both directions

- The invitations screen takes the applicant's own `FMER1.` enrollment code,
  decodes its request ID, and refuses a code that belongs to another device,
  then issues `FMRC1.` for a confirmed received invitation and copies it.
- The home screen accepts a pasted `FMRC1.` and runs the owner-side acceptance
  service against the pending requests it holds.

Neither screen approves anything. The owner decision is still the grant, and a
verified claim only says who invited the request.

## Consequences

- Room v12 with `MIGRATION_11_12`, exercised by the JVM migration test from
  every supported start version, including a v10/v11 row that arrives without
  text and a v12 row that keeps its text.
- `SignedInvitationClaim`, its signer, verifier, and codec changed together,
  and the crypto tests cover a claim whose embedded key does not match its
  claimed device key ID.
- The claim's request ID still comes from the applicant's enrollment code, not
  from the enrollment request payload, so the reviewed enrollment protocol is
  unchanged.
- Not implemented, and not claimed: an invitation reference inside the owner
  decision, distributed revocation, key rotation after removal, recovery, and
  any forward secrecy beyond the symmetric ratchet of ADR 0025. The BLE and
  Compose paths here have still never run on a device or an emulator.
