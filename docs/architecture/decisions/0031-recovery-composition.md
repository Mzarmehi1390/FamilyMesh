# ADR 0031 — Recovery is removal plus re-invitation

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0027 (removal propagation), ADR 0019/0020/0022 (invitation
  and onboarding), ADR 0026 (claim), ADR 0029 (owner decision ledger and its
  finalization match), ADR 0003/0006 (protocol drafts).

## Context

The product lists recovery as a capability. Read literally it could mean three
different things:

1. a person who lost a phone gets a replacement phone into the family;
2. the family can read messages that the lost device held;
3. the family can hand ownership to another device.

Only the first is implementable with the primitives that already exist and that
this project has accepted. The second needs key escrow or a backup of the message
store, and the third needs an ownership-transfer protocol that ADR 0002/0003 list
as unapproved. None of them may be invented locally.

## Decision

Recovery, in v1, is **the documented composition of the flows already in the
app**, run by the family owner:

1. **Remove the lost installation.** The owner removes it from the device list
   (ADR 0021) and, if the remaining devices are reachable, sends the removal
   notice (ADR 0027), so they stop resolving it as a member and stop sealing to
   its key.
2. **Invite the replacement installation.** The owner creates and shares a signed
   invitation (ADR 0020), the replacement confirms the fingerprint out of band and
   stores it (ADR 0022), and it carries a claim for its own enrollment request
   (ADR 0026).
3. **Approve and finalize.** The owner checks the claim and issues an approval
   with the exact recorded artifact (ADR 0029), and the replacement's acceptance
   finalizes against that record (ADR 0029 follow-up).

Nothing new is stored and no new artifact is invented; each step is one of the
existing typed flows, and every step already fails closed on its own.

## What recovery explicitly does not do

- **No key escrow or backup**: messages that only the lost installation held are
  gone. The family cannot read them, and this project does not claim otherwise.
- **No message history transfer**: the replacement starts with no messages.
- **No ownership transfer**: the pinned initial owner never changes here; an owner
  recovery is a separate, unapproved protocol (ADR 0002, 0012 non-goals).
- **No key rotation**: the remaining devices keep their pairwise keys; only the
  removed device's key and chains are deleted (ADR 0027 limitation).
- **No protection against the lost device**: until step 1 reaches every device,
  the lost installation still resolves locally where the notice did not arrive,
  and a person holding it can still read what was already stored there.

The home screen and the status file say exactly this, so the app does not present
a shortcut as a security guarantee.

## Consequences

- The existing removal, propagation, invitation, claim, issuance, and finalization
  paths are unchanged; their tests are the recovery tests.
- The owner runs the three steps by hand in order; a wrong order is refused by
  the flow that is out of order (a claim cannot be issued for a removed device,
  an invitation cannot outlive its window, and finalization needs the ledger).
- The roadmap keeps escrow, ownership transfer, and old-message recovery open.
