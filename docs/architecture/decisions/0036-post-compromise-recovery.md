# 0036. Post-compromise recovery through mutual rotation

Date: 2026-02-24

## Status

Accepted (built on the implemented ADR 0035 machinery; device behaviour not
yet verified on hardware)

## Context

ADR 0015 rejected a Signal-style double ratchet, so a device whose
agreement key leaked stayed compromised until its pair re-enrolled. ADR
0035 added the two-phase rotation (prepare, announce in a `REKEY` message
sealed with the pair it replaces, commit) and it runs automatically after a
removal. The roadmap still listed post-compromise recovery as open.

## Decision

Post-compromise recovery is the two-phase rotation run **on both devices,
on demand**:

* Each device's chat settings carries *Rotate my keys* —
  `MeshRuntime.rotateAndBroadcast`, the exact machinery a removal uses:
  prepare a new agreement key while the old one stays active, announce its
  signed binding in a `REKEY` envelope sealed with the old pair, commit and
  reset every chain when at least one peer acknowledged.
* The user runs it **once on each of the two devices**. After both have
  committed, every pairwise chain of the family is seeded from
  ECDH(new A, new B) — key material neither side's old leak exposes.
* One rotation alone does not recover: an attacker holding the other
  device's old agreement private key could still derive
  ECDH(new A, old B). The mutual run is the recovery; the note on the
  button says so in both languages.
* No automatic cascade runs on applying a `REKEY`: an automatic
  rotate-on-apply would alternate forever between two devices. The user is
  the trigger; the ledger and monotonic checks of ADR 0035 still make a
  replayed or forged announcement harmless.

## Consequences

This is not an automatic ratchet: recovery is deliberate, and it requires
reachability between the two devices at the moment of rotation (a peer that
misses the announcement falls out of sync and is re-established as ADR 0035
says). What it buys is post-compromise recovery **without re-enrollment** —
the ceremony of ADR 0022 is not needed after a cleaning, only two button
presses — and it reuses code that `AgreementKeyRotationTest` already proves
end to end. A full double ratchet (per-message DH steps with skipped
counters) remains a possible future design; it needs a new envelope header
and is deferred until a second implementation exists for review, the same
gate ADR 0003 recorded for COSE.

## Correction (2026-12-13)

The review after this ADR found a defect the single rotation of a removal
never reached: the Keystore held the prepared key in one fixed slot and
[`commitAgreementKey`] deleted the previous *active alias* after switching.
After the first rotation the previous active alias is that fixed slot, so a
second rotation in a row — exactly what recovery asks the user to run —
deleted the freshly committed key and broke every pair. The manager now
rotates between two stable slots (`AgreementKeySlots`): preparation and
discard only ever touch the inactive one, a commit validates that the
prepared key is the inactive slot's, writes the active alias before deleting
the previous one, and restores the previous selection when the disk write
fails. All Keystore operations of that class are serialized with a mutex, so
a removal rotation and a recovery rotation cannot interleave.
`AgreementKeySlotsTest` pins the slot arithmetic; two rotations in a row
keep both keys alive up to the commit of the second.

