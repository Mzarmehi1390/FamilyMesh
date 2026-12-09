# ADR 0023 — Room and migration tests run on the JVM

- Status: **Accepted by the project owner** (2026-12-09)
- Related: ADR 0009 and ADR 0014 (Room migration and instrumentation test
  plan), ADR 0016 (message store), ADR 0019 (invitation store).

## Context

The storage tests were Android instrumentation tests driven by an emulator
job. On the hosted runner that emulator repeatedly never started: the job
ended with `Timeout waiting for emulator to boot` after 16 to 35 minutes and
Gradle never ran. The Room v8 and v9 migrations, the messaging DAO, the
invitation DAO, and the local resolver have therefore never executed, even
though they are the parts most likely to break silently.

A test that never runs is worse than a weaker test that always runs.

## Decision

- The five storage tests move from `src/androidTest` to `src/test` and run
  with Robolectric at API 34 as part of `testDebugUnitTest`.
- The emulator job is removed from `android-ci.yml`. `verify` is the only
  job, so every push runs the DAO, resolver, and migration tests.
- The migration test builds each historical schema from the statements the
  migration chain assumes, opens it through Room with all migrations, and then
  checks rows, indices, foreign keys, and constraints. The exported schema
  snapshot only contains the current version, so no historical fixtures were
  available; feeding the test from assets was tried and dropped because the
  asset merge ran before KSP produced the files.
- `unitTests.isIncludeAndroidResources = true` is enabled for `:core:storage`,
  which Robolectric needs to read the Room manifest and resources.

## What this proves and what it does not

Robolectric runs real SQLite through the Android framework classes, so the
migrations, constraints, cascades, and transactions are executed, not
simulated. It does not prove behaviour on a real device or a specific OEM
build, Keystore behaviour, BLE behaviour, performance, SQLite version
differences, or storage pressure. Those remain device-testing items, and none
of them is claimed by this ADR.

## Consequences

- CI catches schema and migration regressions on every push.
- Robolectric and `androidx.test:core` are added as test-only dependencies
  for `:core:storage`. They run on the JVM and add nothing to the APK.
- The instrumentation configuration stays in place for a future device job,
  but no device job runs in CI now.
- The historical schemas the migration test builds are not authentic exports.
  A mismatch between them and a real historical release would go unnoticed, so
  checking in authentic fixtures, or generating them from historical commits,
  is still required before a released database must be upgraded in the field.
