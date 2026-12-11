# 0035. Two-phase pairwise key rotation after a removal

Date: 2026-02-24

## Status

Accepted (implementation follows this ADR; device behaviour is not yet
verified on hardware)

## Context

ADR 0027 propagates a removal notice, but the remaining devices keep their
agreement keys and ratchet chains, so the roadmap item "rotate the pairwise
key and chains after a removal" stayed open. A naive rotation — generate a
new agreement key, then announce it — does not work: the announcement is
sealed with the key pair it replaces, and after the local private key is
destroyed the sender can no longer seal anything the receiver can open with
its stored old key. The announcement of a key must exist while the key is
not yet active.

## Decision

Rotation is two-phase and announced in a new `REKEY` content type whose
plaintext is a `FMAB1.` binding text.

* **prepare** — the device generates a new agreement key that stays inactive
  (`DeviceAgreementKeyManager.prepareAgreementKey`; the Keystore
  implementation keeps it under a pending alias and switches aliases on
  commit), and issues its signed binding with the unchanged device signing
  key.
* **announce** — the caller seals the binding text with the *current* key
  pair into a `REKEY` envelope (`MessageSendService.sendRekey`), which is
  deliberately not routed through the ratchet and not stored as a chat
  message: the receiver has not reset its chains yet.
* **apply** — the receiver opens the envelope with the static derivation of
  the current pair, checks that the binding names the sender, verifies the
  signature against the sender's trusted device signing key, refuses a
  binding that is not strictly newer than the stored key's verified time
  (a replay or downgrade), replaces the stored key, and drops both chains of
  the pair (`AgreementKeyAcceptanceService.acceptRekey`).
* **commit** — after at least one peer received the binding, the device
  switches the active key and drops every chain of the family, because they
  were all seeded from the old key material. When no peer is reachable, the
  prepared key is discarded and the old key stays active.

Chains are re-derived lazily from the current key material, so after both
sides converge the ratchet continues from counter 0 on the new keys.

## Consequences

Messages in flight across a rotation window are refused by the receiver
(`MessageKeyDiscarded` or an authentication failure) rather than silently
accepted; the queued-message retry re-seals and delivers them once both
sides are on the new keys. A peer that never receives the binding — offline
during the whole rotation — keeps its stored old key and its pair falls out
of sync; such a pair must be re-established out of band with the existing
key screen or by removal and re-invitation. Committing with only part of the
peers reached has the same effect for the others, so `rotateAndBroadcast`
commits only when at least one peer acknowledged and the UI reports the
applied or invalid announcement. Rotation never approves membership and the
binding still proves only that the signing key produced it; the removed
device never held the pairwise keys of the remaining pairs, so this rotation
is containment for the pairwise links themselves, not a distributed
revocation.
