# 0042. The ceremony rides the mesh: one scan, one tap

Date: 2026-02-25
Status: Accepted

## Context

The pairing ceremony was four QR scans (ADR 0022/0037): the invite, the join
code, the decision, and the acceptance. The family's review said plainly:
connecting must be one scan, not a relay race of screens — and on the owner's
own phone it failed with "not allowed to invite", because the guided
onboarding established the owner but never pinned it, and the membership
resolver answers only from the pin.

## Decision

Two changes, one of them a bug fix:

- **The owner pins itself the moment it establishes its owner trust.** The
  guided onboarding now writes the `trusted_initial_owners` pin right after
  `establishInitialOwner`, so `LocalAuthenticatedMembershipResolver` resolves
  the device's own invitations as authorized. The pin stays what it always
  was: a locally confirmed binding of the family's first owner.
- **The ceremony's signed artifacts travel on the running mesh instead of by
  QR.** After the guest scans the invitation once, `MeshRuntime` dispatches
  every unsealed payload whose text starts with `FMJOIN1.` (join code),
  `FMOD1.` (owner decision), or `FMJA1.` (acceptance) to a new pairing
  channel; the pairing screen sends and receives them through
  `sendPairingArtifact` with retries until the link is up. The owner confirms
  with one tap; the decision, the acceptance, and the finalization follow
  over the radio. All verifications are unchanged — every artifact is still
  the same signed text the same services verify, and none of them travels
  through the message pipeline or gets sealed, because each one authenticates
  itself by design (ADR 0029/0037).

## Consequences

- The ceremony is: owner shows QR → guest scans → guest waits → owner taps
  "accept" once → both sides see "joined". One scan per side, one tap.
- Pairing artifacts ride whatever radio is running (BLE, LAN tunnel, or
  P2P); if no link exists yet, the sender retries until the peers meet.
- The artifacts are public signed texts: an eavesdropper on the link sees the
  same bytes the QR previously showed in the open, and forges nothing, because
  the decision still requires the owner's signature and the finalization
  still requires the owner's recorded issuance.
- A replayed join code still fails its nonce check; a reused decision still
  fails its ledger check.
