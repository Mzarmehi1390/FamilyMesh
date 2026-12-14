package com.familymesh.app.mesh

/**
 * Where the relay endpoint comes from: the persisted relay settings, resolved
 * at start time. Returning null (no endpoint configured) makes the internet
 * relay fail closed, the way every radio without its hardware or permission
 * fails closed.
 */
fun interface RelayEndpointSource {
    operator fun invoke(): String?
}
