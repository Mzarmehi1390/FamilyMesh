# ADR 0021 — Device removal on the local installation

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0018 (device-local membership resolution), ADR 0016 (message
  store), ADR 0007 (separate applicant and owner stores).

## Context

Until now a finalized device record could only be added. Nothing removed one,
so a device that lost its phone or left the family stayed in this
installation's records forever, and its conversation and stored agreement key
stayed usable.

## Decisions

### D1 — Removal is authorized, never a local flag

`DeviceRemovalService` asks `FamilyAuthorizationService` for `REVOKE_MEMBER`
for the acting device. A denied, unverified, or unavailable actor gets
`NotAuthorized`, and nothing changes. The caller cannot supply a role, and the
UI cannot bypass the check.

### D2 — The pinned initial owner is protected

The owner is the trust anchor of the family. When the target equals this
installation's pinned owner device key, the service returns `TargetIsOwner`
and removes nothing. Ownership transfer is a separate, unimplemented operation
and must not be improvised through removal.

### D3 — Self-removal is refused

A device cannot remove itself through this operation. Clearing one's own
records would look like leaving the family while leaving every peer's
records untouched, so it needs its own reviewed flow.

### D4 — Removal cleans up the local consequences

On success the service removes the authenticated-device record, the stored
peer agreement key, the conversation with all of its messages, and both
ratchet chains for that peer. Message content and chain state for that
device are not retained after removal.

### D5 — Removal is local and is not revocation everywhere

This changes one installation's database. Other installations, and the
removed device itself, learn nothing. It must not be presented as a
distributed revocation, and a device removed here can still be resolved from
its own records and can still hold the old pairwise key. Propagating removal
before claiming revocation, and rotating the pairwise key afterwards, are the
next required steps.

## Consequences

- Implemented: `DeviceRemovalService`, `DeviceMembershipRepository`, the
  deletion paths on the messaging and agreement-key repositories, a removal
  action per authenticated device in the chat screen, and unit tests for the
  owner, admin, unverified actor, protected owner, self-removal, and missing
  target cases.
- Not implemented: distributed revocation, key rotation after removal,
  self-leave, ownership transfer, recovery, and any notification to peers.
