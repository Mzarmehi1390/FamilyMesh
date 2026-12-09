# ADR 0018 — Device-local membership resolution

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0007 (separate applicant and owner stores), ADR 0016 (message
  store and pipeline), ADR 0017 (BLE link).

## Context

`FamilyAuthorizationService` has always defaulted to
`DenyAllFamilyMembershipResolver`, which is honest but leaves every
authorization request unverifiable forever. The repository now has two kinds
of locally verified membership evidence: the owner key pinned during the
initial-owner ceremony, and the authenticated-device records produced by
owner-side finalization.

## Decisions

### D1 — Resolve only from locally verified records

`LocalAuthenticatedMembershipResolver` answers from exactly two places:

1. the family's pinned initial owner (`trusted_initial_owners`), resolved as
   `OWNER`, with the pin time as its membership version;
2. a finalized authenticated device of that family, resolved to its recorded
   role, with the join time as its membership version.

Nothing else is evidence. Local member-list metadata, a display name, a
conversation row, a peer agreement key, or a caller-supplied role are never
accepted, and a corrupt role string resolves to `null`.

### D2 — This is a device-local view, not global membership

The resolver's answer is a statement about this installation's records. If a
device was removed on another installation, if ownership was transferred, or
if a role changed, this database does not know. The resolver must therefore
not be used to claim globally current membership, revocation, or recovery, and
the app must not present it as such.

### D3 — Fail closed on every unexpected input

Blank identifiers, an unknown device, another family, a missing pin, and an
unparseable role all return `null`, and `FamilyAuthorizationService` maps
`null` to `ActorNotVerified`. A resolver exception maps to
`ResolverUnavailable`; neither result grants permission.

### D4 — Not yet enforced at every boundary

The resolver is registered so the authorization service can be used by the
invitation, role, and device-removal flows that come next. Those flows do not
exist yet, and no current UI action authorizes anything through it. This ADR
does not make the app's existing state changes permission-checked.

## Consequences

- Implemented: `LocalAuthenticatedMembershipResolver`, one DAO lookup by
  `(familySpaceId, deviceKeyId)`, and instrumentation coverage for the owner,
  member, unknown-device, and other-family cases.
- Still open: cross-device membership propagation, ownership transfer, device
  removal, revocation, recovery, and an invitation lifecycle. Until those
  exist, a removed device can still be resolved here.
- The message layer does not depend on this resolver; it checks the envelope
  sender against its stored peer key and authenticated-device record.
