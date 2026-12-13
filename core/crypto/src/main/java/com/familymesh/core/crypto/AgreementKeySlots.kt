package com.familymesh.core.crypto

/** Stable Keystore slots, including aliases used by existing installations. */
internal object AgreementKeySlots {
    const val INITIAL = "familymesh.device.agreement.v1"
    const val SECONDARY = "familymesh.device.agreement.pending"

    /** Only the inactive slot may be overwritten when preparing or discarding a key. */
    fun inactive(active: String): String = when (active) {
        INITIAL -> SECONDARY
        SECONDARY -> INITIAL
        else -> throw DeviceAgreementKeyException.CorruptKeyMaterial()
    }
}
