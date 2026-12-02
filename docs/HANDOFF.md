## 2026-12-02 — Add more COSE sketch negative self-checks for empty exact-decision, created-at type, and oversize role

- Added pure-Kotlin rejection cases for empty exact-owner-decision, created-at as tstr, and oversize role. Expected to keep CI green.
- Previous Android CI on the unit-test fix is expected green.
- No runtime, schema, protocol, or authorization change. Room remains v7. ADR 0006/0008/0012 gates unchanged.
- Android CI on develop/agent-ready will re-run and is expected to return green.

# FamilyMesh — AI / automation handoff

**Repository:** https://github.com/Mzarmehi1390/FamilyMesh  
**Default branch:** `main`  
**Agent-oriented docs branch (if unmerged):** `develop/agent-ready`

This file is the short entry point. Detailed history lives in the longer docs.

## Current engineering focus (do this next)

From HANDOVER (verify against latest `main` each run):

1. Prefer **green CI** and expanding Room migration / instrumentation coverage.
2. **Do not** implement Room v8 owner-ledger / FMJA1 digest until ADR gates (0006 expiry policy, 0008/0012 design approval) are satisfied.
3. Protocol review remains open. Continue self-checked negative cases without claiming production COSE.
4. PR #2 contains a pinned Gradle 8.13 Wrapper candidate and remains Draft/unmerged.

## What NOT to do

- Replace decentralized design with a central chat server
- Claim security properties that are not implemented
- Open authorization to “allow all” for convenience
