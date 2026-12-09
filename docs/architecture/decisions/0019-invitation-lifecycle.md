# ADR 0019 — Invitation lifecycle

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0018 (device-local membership resolution), ADR 0006 (time
  semantics), the membership design in
  `docs/architecture/membership-and-invitations.md`.

## Context

The membership design describes invitations as time-limited, single-use,
role-bounded offers. Nothing implemented them, so a new family member could
only be added through a manually prepared enrollment request that the owner
already knew about.

## Decisions

### D1 — An invitation is a bearer offer, not membership

`FamilyInvitation` carries a family space, a proposed role, a creation time,
an expiry, a state, and (once redeemed) the redeeming device key ID. Storing
or redeeming an invitation never grants a role, never creates an
authenticated-device record, and never bypasses the owner decision. The
owner still decides on the resulting enrollment request.

### D2 — Expiry is evaluated at use time, never by a timer

`InvitationLifecyclePolicy.effectiveState` computes `EXPIRED` from the
caller's clock when the invitation is used or displayed. An offline device
needs no background job, and a skewed clock can only make an invitation look
expired earlier, never usable later.

### D3 — Single use, with one transition per outcome

`PENDING` becomes `REDEEMED`, `REVOKED`, or `EXPIRED`, and a terminal state
never transitions again. A second redemption is refused with
`AlreadyRedeemed`, an expired one with `Expired`, and a revoked one with
`Revoked`. `REDEEMED` requires both a redeeming device key ID and a redemption
time; a record with one but not the other is rejected at construction.

### D4 — Invitation lifetime is bounded to seven days

`MAX_LIFETIME_MILLIS` is seven days. The persisted creation and expiry are
part of the record, so a longer lifetime is a visible review question rather
than an invisible default.

### D5 — The inviter's authority is checked at redemption

`InvitationRepository.redeemInvitation` is a persistence operation, not an
authorization decision. A caller must resolve the inviter's authority through
`FamilyAuthorizationService` with `CREATE_INVITATION` / `APPROVE_MEMBER_ENROLLMENT`
before it redeems on the inviter's behalf. Redemption is atomic and returns a
typed result, so two devices cannot consume one invitation concurrently.

## Consequences

- Implemented: the invitation domain model, the pure lifecycle policy, the
  repository contract, and unit tests for expiry, single use, revocation, and
  inconsistent records.
- Not implemented: Room persistence (schema v9), invitation text encoding,
  redemption UI, and the wiring that turns a redemption into an enrollment
  request. Those are the next invitation increment.
- Still absent: device removal, revocation propagation, ownership transfer,
  and recovery. An invitation never implies any of them.
