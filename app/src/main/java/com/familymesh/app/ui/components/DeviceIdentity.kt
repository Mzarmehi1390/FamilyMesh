package com.familymesh.app.ui.components

import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceKeyManagerException
import com.familymesh.core.identity.DevicePublicIdentity

/**
 * The identity this installation signs with, created on the spot when the
 * installation has none yet.
 *
 * A step that has to sign something must not dead-end on a missing key, which
 * is what a fresh install looked like: the owner button stayed disabled with no
 * way past it. The key is created here instead, once, and an existing identity
 * is never replaced — [DeviceKeyManager.createPublicIdentity] refuses to
 * overwrite one. A key that exists but cannot be read returns null: a broken
 * key is not a new device, and replacing it silently would be a recovery.
 */
suspend fun DeviceKeyManager.ensurePublicIdentity(): DevicePublicIdentity? {
    runCatching { getPublicIdentity() }.getOrNull()?.let { return it }
    return runCatching { createPublicIdentity() }.getOrElse { failure ->
        if (failure is DeviceKeyManagerException.IdentityAlreadyExists) {
            runCatching { getPublicIdentity() }.getOrNull()
        } else {
            null
        }
    }
}
