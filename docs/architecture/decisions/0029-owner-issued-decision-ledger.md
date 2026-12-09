# ADR 0029 — Owner-issued decision ledger

- Status: **Accepted by the project owner** (2026-12-10), for the ledger only
- Related: ADR 0008 (proposal and state model), ADR 0013 (issuance audit),
  ADR 0011 (finalization replay exactness), ADR 0016/0027 (Room versions).

## Context

ADR 0008 and ADR 0013 found the same gap: the owner device signs an `FMOD1`
decision and shows it in the screen, but nothing durable records that it was
issued. A restart loses it, the same pending request can be signed again with a
different outcome or timestamp, and finalization has nothing to compare the
nested artifact with.

ADR 0008 is a design proposal with seven implementation steps and an expiry
policy that is still open. This ADR accepts the part that does not depend on
that policy and leaves the rest explicitly unaccepted.

## Decisions

### D1 — A separate owner-side ledger, schema v13

Room v13 adds `owner_issued_decisions`, keyed by `(familySpaceId, requestId)`
and cascading from `family_spaces`, with the exact `FMOD1` text:

- `familySpaceId`, `requestId`;
- `applicantDeviceKeyId`, `ownerDeviceKeyId`;
- `outcome` (`APPROVED` or `REJECTED`);
- `decidedAtEpochMillis`;
- `decisionText` (the exact signed artifact, not a digest);
- `recordedAtEpochMillis`.

`decisionText` is kept because the applicant's acceptance binds that exact
text, so a digest would break the existing artifact chain. The applicant-side
`enrollment_decisions` table is untouched and keeps its meaning.

### D2 — The first artifact wins

`OwnerDecisionDao.recordIssuedDecision` runs in one transaction: it returns
`ALREADY_RECORDED` for the same signed artifact (the local recording time is
not part of the artifact, so a later recording is still idempotent),
`CONFLICT` for a different artifact on the same request, and `RECORDED` only
when the insert succeeded. A conflicting artifact never overwrites the first.

### D3 — Issuance is one use case

`OwnerDecisionIssuanceService` looks for a recorded artifact first. When one
exists it is returned as `AlreadyIssued`, with its outcome, instead of signing
a second statement — a rejection already recorded is therefore never replaced
by an approval. Otherwise it signs through `EnrollmentDecisionSigner`, which is
still the only place that checks the local owner anchor and the decision
window, records the exact text, and only reports `Issued` when the write
succeeded. A storage failure is `Unavailable`, never a silent success.

### D4 — The home screen issues through the use case

The Approve and Reject actions call the service instead of signing inline, so
every decision the app shows was recorded before it was shown, and a repeat
action shows the artifact already on disk.

## Consequences

Tested on the JVM:

- `OwnerDecisionDaoTest`: the first artifact, idempotent repeat, conflicting
  artifact keeps the first, cascade on family deletion, unknown request.
- `OwnerDecisionIssuanceServiceTest`: issued and recorded, a second issue
  returns the recorded artifact, a non-owner device issues nothing, a request
  outside its window, a blank time, and a storage failure.
- `FamilyMeshMigrationTest` now covers versions `1..13` and validates the new
  table and its two indices.

Still unaccepted from ADR 0008, and therefore not implemented:

- deriving or materializing the inbox states (`APPROVED_WAITING_ACCEPTANCE`,
  `REJECTED`, `FINALIZED`, `EXPIRED`) from the records;
- requiring the owner ledger match during `FMJA1` finalization;
- the expiry policy between a receipt deadline and a signed-event deadline,
  which ADR 0006 leaves open. No `EXPIRED` transition exists.
- The owner decision payload still does not reference an invitation.



## Follow-up — the ledger is required at finalization

Finalization now requires the ledger. `EnrollmentFinalizationService` takes
the ledger and, after both signatures verify, compares the exact
`EnrollmentDecisionTextCodec.encode(acceptance.decision)` with the recorded
artifact for that request:

- no record: `OwnerDecisionNotRecorded`, so nothing is finalized;
- a different artifact: `OwnerDecisionMismatch`, so nothing is finalized;
- a matching artifact: finalization proceeds as before.

The parameter is required, not optional, so no caller can finalize without a
ledger; the app always passes the Room-backed one. `EnrollmentFinalization-
ServiceTest` keeps its earlier cases with a ledger that holds the exact text of
the decision under test and adds the two fail-closed cases.

Still unaccepted: the derived inbox states and the expiry policy. The
`AlreadyFinalized` replay path does not consult the ledger, because it only
confirms a record that was already created through this check.



## Follow-up — the inbox state is derived, not stored

`OwnerInboxService` derives one state per pending request from the ledger:

- no record: `PENDING_REVIEW`;
- an approval recorded: `APPROVED_WAITING_ACCEPTANCE`;
- a rejection recorded: `REJECTED`, which is terminal for the request.

Nothing is materialized, so the ledger stays the only source of truth for
"what this device issued", and the request list stays the only source for
"what is still pending". A finalized request leaves the pending list, so
`FINALIZED` is not a state of this view, and `EXPIRED` is not derived because
ADR 0006 leaves the policy open.

The home screen derives these states once per request list and disables the
decision actions for a terminal request. `OwnerInboxServiceTest` covers the
three states and an unreadable ledger.
