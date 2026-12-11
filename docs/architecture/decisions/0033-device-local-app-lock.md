# ADR 0033 — A device-local PIN app lock

- Status: **Accepted by the project owner** (2026-12-10)
- Related: ADR 0015 (message encryption), ADR 0018 (device-local state),
  ADR 0032 (peer display name), `docs/ux.md` (the zemzeme flow)

## Context

The reference flow offers an optional app lock: a PIN with biometrics, asked
whenever the app comes back to the foreground, so a phone that is handed to
someone else does not show the conversation list.

This project has no account to sign in to. The only secrets it holds are the
device key in Android Keystore and the local database of families, devices,
invitations, and messages. A lock can therefore only be a **device-local gate**
in front of the screens; it is not authentication to another device, and it
cannot be a login.

## Decision

1. **The lock is a PIN of 6 to 12 digits.** It is stretched with
   PBKDF2-HMAC-SHA256 (120 000 iterations, 16-byte random salt, 32-byte key
   length). Only the salt, the iteration count, and the hash are written, to the
   app's own Preferences DataStore; the PIN itself is never stored, logged, or
   copied anywhere.
2. **The comparison is constant time** (`MessageDigest.isEqual`), so a wrong PIN
   reveals nothing about the stored hash.
3. **The lock gates the screens, and encrypts nothing itself.** Message content
   is protected by ADR 0015, and the local store is protected by the app's own
   sandbox. A lock is not a substitute for either: someone who can read the
   app's data directory directly, or who has a rooted device, is not stopped by
   it. The app already disables Android automatic backup, so the data directory
   is not copied off the device by the platform.
4. **There is no recovery.** A forgotten PIN has no reset, no recovery code,
   and no escrow: the only way back is to clear the app's data, which deletes
   every family, device record, invitation, and message on the installation. The
   lock screen and the setup row say exactly this before the lock is turned on.
5. **The lock is checked per app start.** The gate is shown while the process
   starts locked and is dismissed until the process ends; a warm process that
   returns to the foreground is not asked again. This is recorded as a
   limitation rather than presented as full foreground locking.
6. **Biometrics are not added.** A fingerprint or face unlock needs the
   `androidx.biometric` dependency, which the owner has not asked for; PIN is
   the whole of the lock in this build, and biometric unlock stays open in the
   roadmap.

## Consequences

- `AppLockPinPolicy` holds the derivation, the constant-time comparison, and
  the PIN rules, and is unit tested on the JVM.
- `AppLockRepository` is implemented over the existing small settings store, so
  there is no Room change and no migration.
- The app shows `AppLockScreen` before anything else while the lock is on, and
  the setup list gains an "App lock" row that turns it on with two typed PINs or
  off again.
- The lock is described as a screen gate everywhere; the README, `docs/ux.md`,
  and the status file must not claim that it encrypts the store.
