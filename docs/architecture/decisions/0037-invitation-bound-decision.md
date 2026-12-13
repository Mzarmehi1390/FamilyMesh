# ADR 0037 — The owner decision names the invitation

- Status: **Implemented by the agent**, awaiting the project owner's review
- Related: ADR 0026 (invitation claim carriage), ADR 0029 (owner ledger),
  ADR 0011 (finalization replay exactness), ADR 0008 (proposal and state
  model), ADR 0016/0027 (Room versions), ADR 0032 (a v2 payload that kept the
  v1 artifacts valid)

## Context

The invitation path is complete on both sides, with one gap left over from
ADR 0026: the verified claim is dropped.

1. An applicant confirms an invitation and signs an `FMRC1.` claim for its own
   enrollment request.
2. The owner device verifies that claim — the invitation, its window, the
   invited role, the inviter's authority, and both signatures — and shows the
   result.
3. The owner then approves the request, and the `FMOD1.` decision it signs
   says nothing about the invitation the request was invited by.

So the owner's ledger can say "this installation approved request R", but not
"request R came from invitation I", and nothing durable survives the step
between verifying a claim and issuing the decision: a restart in between loses
the connection entirely, and the same request could be approved as if it had
never been invited.

ADR 0029 recorded this as unaccepted work: "The owner decision payload still
does not reference an invitation."

## Decisions

### D1 — The verified claim is recorded on the pending request

Room v16 adds `pending_enrollment_requests.invitationId`, `TEXT NOT NULL
DEFAULT ''`, and `MIGRATION_15_16`. An empty value means "no invitation was
claimed for this request", which is what every row written before v16 says.

`EnrollmentFinalizationRepository` gains one write:

```kotlin
suspend fun recordVerifiedInvitation(
    familySpaceId: String,
    requestId: String,
    invitationId: String,
): Boolean
```

It binds the first invitation and never overwrites one:

- the row is still pending and unbound: the invitation is stored, `true`;
- the row is already bound to the same invitation: `true`, idempotent, so a
  repeated claim for the same invitation is not an error;
- the row is already bound to a different invitation: `false`, and nothing is
  written;
- the request is gone, or the write failed: `false`.

`InvitationClaimAcceptanceService.verifyClaim` records the verified claim's
invitation and reports `Verified` only when the binding was written or already
held — the same shape every other acceptance service in this project has
(verify, then store, then report). The result gains
`Result.ClaimNotRecorded` so a failed write is a typed answer rather than a
silent success.

### D2 — The decision carries the invitation, and only when there is one

`SignedEnrollmentDecision` gains `invitationId: String`, defaulting to `""`.

The signed bytes stay exactly as they are for a decision that names no
invitation:

- empty: the payload is `FamilyMesh:enrollment-decision:v1\0`, version `1`,
  and `FMOD1.` is written as version 1 — byte for byte what ADR 0029's
  artifacts already are, so every stored text, ledger row, and `FMJA1.`
  acceptance keeps verifying;
- present: the payload is `FamilyMesh:enrollment-decision:v2\0`, version `2`,
  with the invitation field after the owner key ID, and `FMOD1.` is written as
  version 2 with that field.

The two payloads are distinct domains rather than one versioned layout, so an
invitation can never be stripped from a decision and re-interpreted as a
version-1 statement, and `EnrollmentDecisionTextCodec.decode` accepts both
versions. `EnrollmentAcceptance` is untouched: it already signs the exact
decision text, so binding the invitation binds it under the applicant's
signature as well.

`EnrollmentDecisionSigner.sign` takes the invitation from the pending request it
is already given, so no caller can approve a request "without" an invitation
the request records.

### D3 — The ledger records the invitation

Room v16 adds `owner_issued_decisions.invitationId`, `TEXT NOT NULL DEFAULT
''`, and the open of `OwnerIssuedDecision` carries it. `OwnerDecisionDao`'s
conflict comparison includes the field, so a second artifact that names a
different invitation is `CONFLICT` like any other different statement, and the
first artifact still wins.

`OwnerInboxEntry` exposes the request, which already carries the invitation, so
the owner's list can say which invitation a request came from without a second
query.

### D4 — Finalization fails closed on a mismatch

`EnrollmentFinalizationService` already requires the acceptance's decision text
to equal the artifact the ledger recorded. It adds one check before that
comparison:

- the pending request records an invitation and the acceptance's decision names
  a different one → `InvitationBindingMismatch`, and nothing is finalized;
- the request records none → the decision must name none.

The new outcome is typed, like `OwnerDecisionNotRecorded` and
`OwnerDecisionMismatch`, so the screen prints a sentence instead of a stack
trace.

### D5 — Nothing else is bound

This ADR does not change:

- the enrollment request payload or `FMER1.`, so the reviewed enrollment
  protocol is unchanged and the claim still carries the invitation;
- `FMRC1.`, whose `invitationId` is already signed by the applicant;
- `FMJA1.`, which binds the decision text and therefore the invitation;
- the invitation's own lifecycle: a recorded invitation is **not** atomically
  marked redeemed, because the invitation belongs to the inviter's installation
  and that device may not be this one. A future cross-device step owns that.
- COSE, which ADR 0015 still defers.

## Consequences

Planned by file, all testable on the JVM with no device:

- `core/identity`: `EnrollmentDecision` (the field, the two payloads, the
  codec's two versions), `EnrollmentDecisionSigner` (the request's
  invitation), `EnrollmentFinalizationService` (the new outcome).
  `EnrollmentDecisionTest` adds a v2 round trip, a v1 text that still decodes,
  and a tampered invitation field; `EnrollmentFinalizationServiceTest` adds the
  mismatch and the match.
- `core/common`: `PendingEnrollmentRequest.invitationId`, the repository
  method, and `OwnerIssuedDecision.invitationId` (bounded like the other
  identifiers).
- `core/storage`: the two columns, `MIGRATION_15_16`, the DAO's binding write
  and conflict comparison. `FamilyMeshMigrationTest` closes the whole chain to
  v16 from every start version it covers (`1..13`); it does not yet start at
  v14 or v15.
- `core/messaging`: `InvitationClaimAcceptanceService` writes the binding and
  reports the new failure; `InvitationClaimAcceptanceServiceTest` builds the
  request it is given, so its fake answers the binding from that request.
- `docs` and the screens: the owner inbox row names the invitation, the
  roadmap line closes, and `docs/architecture/membership-and-invitations.md`
  says what the decision now binds.

Still unaccepted, and therefore still open after this: cross-device membership
synchronisation, distributed revocation, atomic invitation redemption, the
expiry policy of ADR 0006, and the DH ratchet of ADR 0036.



## Follow-up — implemented as designed

D1 and D3 are in the code as Room v16 with `MIGRATION_15_16`: both new
columns are `TEXT NOT NULL DEFAULT ''`, so a row written before them reads as
"no invitation", and no backfill is invented. `EnrollmentNonceDao` binds a
request's invitation only while it is pending and unbound, so the first claim
wins and a second invitation is refused without writing.

D2 is `SignedEnrollmentDecision.invitationId`: an empty field keeps the
version-1 domain and payload byte for byte, a bound decision signs
`FamilyMesh:enrollment-decision:v2` with the invitation field, and
`EnrollmentDecisionTextCodec` writes and reads both versions. The signer takes
the invitation from the request it already receives, so no caller chooses it.

D4 is `EnrollmentFinalizationOutcome.InvitationBindingMismatch`, checked after
the ledger comparison and before the write. It is exact equality, so a request
that records an invitation cannot be finalized by a decision that names none,
and the other way round. The order matters in the app: a claim is verified
(and its invitation recorded) before the owner approves, which is the order the
setup screen already follows.

`InvitationClaimAcceptanceService` writes the binding after the inviter's
authority check and reports `Verified` only when it was written or already
held; a request that is gone or already bound to another invitation is the new
typed `ClaimNotRecorded`, which the setup screen prints as a sentence.

What is still open: the owner inbox prints the invitation under the request it
belongs to, and its state as a translated sentence rather than an enum name,
but no automated test covers those two lines — they are compiled, not read on a
phone — and `FamilyMeshMigrationTest` still starts from versions 1..13, so a
v15 database that already holds a request and a decision is not exercised as a
start version. Neither blocks the others.
