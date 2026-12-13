package com.familymesh.core.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AgreementKeySlotsTest {
    @Test
    fun repeatedRotationsNeverReuseTheActiveSlotForPreparation() {
        var active = AgreementKeySlots.INITIAL
        repeat(4) {
            val prepared = AgreementKeySlots.inactive(active)
            assertNotEquals(active, prepared)
            active = prepared
        }
        assertEquals(AgreementKeySlots.INITIAL, active)
    }

    @Test
    fun anInstallationThatAlreadyRotatedKeepsItsLegacyActiveAlias() {
        assertEquals("familymesh.device.agreement.pending", AgreementKeySlots.SECONDARY)
        assertEquals(
            "familymesh.device.agreement.v1",
            AgreementKeySlots.inactive("familymesh.device.agreement.pending"),
        )
    }

    @Test(expected = DeviceAgreementKeyException.CorruptKeyMaterial::class)
    fun unknownActiveAliasDoesNotSelectAKeyToOverwrite() {
        AgreementKeySlots.inactive("unknown")
    }
}
