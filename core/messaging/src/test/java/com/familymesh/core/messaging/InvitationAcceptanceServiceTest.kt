package com.familymesh.core.messaging

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.identity.DeviceMessageSigner
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitationAcceptanceServiceTest {

    private val service = InvitationAcceptanceService()
    private val now = 1_000L

    @Test
    fun acceptsAnAuthenticInvitationForThisFamily() = runBlocking {
        val keyPair = generateP256KeyPair()
        val text = invitationText(keyPair, expiresAtEpochMillis = 61_000L)

        val result = service.accept(text, "family-1", keyPair.public.encoded, now)

        assertTrue(result.toString(), result is InvitationAcceptanceResult.Accepted)
        val invitation = (result as InvitationAcceptanceResult.Accepted).invitation
        assertEquals("family-1", invitation.familySpaceId)
        assertEquals(FamilyRole.MEMBER, invitation.role)
    }

    @Test
    fun refusesAnInvitationForAnotherFamily() = runBlocking {
        val keyPair = generateP256KeyPair()
        val text = invitationText(keyPair, expiresAtEpochMillis = 61_000L)

        assertEquals(
            InvitationAcceptanceResult.OtherFamily,
            service.accept(text, "family-2", keyPair.public.encoded, now),
        )
    }

    @Test
    fun refusesAnExpiredInvitation() = runBlocking {
        val keyPair = generateP256KeyPair()
        val text = invitationText(keyPair, expiresAtEpochMillis = 61_000L)

        assertEquals(
            InvitationAcceptanceResult.Expired,
            service.accept(text, "family-1", keyPair.public.encoded, 61_000L),
        )
    }

    @Test
    fun refusesAnotherSigningKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val other = generateP256KeyPair()
        val text = invitationText(keyPair, expiresAtEpochMillis = 61_000L)

        assertEquals(
            InvitationAcceptanceResult.AuthenticationFailed,
            service.accept(text, "family-1", other.public.encoded, now),
        )
    }

    @Test
    fun refusesTextThatIsNotAnInvitation() = runBlocking {
        val keyPair = generateP256KeyPair()

        assertEquals(
            InvitationAcceptanceResult.InvalidText,
            service.accept("hello", "family-1", keyPair.public.encoded, now),
        )
        assertEquals(
            InvitationAcceptanceResult.InvalidText,
            service.accept("FMIV1.", "family-1", keyPair.public.encoded, now),
        )
    }

    private suspend fun invitationText(
        keyPair: KeyPair,
        expiresAtEpochMillis: Long,
    ): String {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 500L,
            expiresAtEpochMillis = expiresAtEpochMillis,
        )
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, "device-owner")
        return SignedFamilyInvitationTextCodec.encode(signed)
    }

    private fun generateP256KeyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec("secp256r1"))
            generateKeyPair()
        }

    private class TestSigner(private val privateKey: PrivateKey) : DeviceMessageSigner {
        override suspend fun sign(message: ByteArray): ByteArray =
            Signature.getInstance("SHA256withECDSA").run {
                initSign(privateKey)
                update(message)
                sign()
            }
    }
}
