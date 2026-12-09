package com.familymesh.core.crypto

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.identity.DeviceMessageSigner
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SignedFamilyInvitationTest {

    private val invitation = FamilyInvitation(
        id = "invitation-1",
        familySpaceId = "family-1",
        role = FamilyRole.MEMBER,
        createdAtEpochMillis = 1_000L,
        expiresAtEpochMillis = 61_000L,
    )

    @Test
    fun verifiesAnInvitationSignedByTheInvitingDevice() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, "device-owner")

        assertTrue(FamilyInvitationVerifier.verify(signed, keyPair.public.encoded))
        assertEquals("device-owner", signed.inviterDeviceKeyId)
        assertEquals(invitation.id, signed.toInvitation().id)
    }

    @Test
    fun rejectsAnInvitationFromAnotherSigningKey() = runBlocking {
        val signer = generateP256KeyPair()
        val other = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(signer.private))
            .sign(invitation, "device-owner")

        assertFalse(FamilyInvitationVerifier.verify(signed, other.public.encoded))
    }

    @Test
    fun rejectsAChangedValidityWindow() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, "device-owner")
        val changed = SignedFamilyInvitation(
            invitationId = signed.invitationId,
            familySpaceId = signed.familySpaceId,
            role = signed.role,
            createdAtEpochMillis = signed.createdAtEpochMillis,
            expiresAtEpochMillis = signed.expiresAtEpochMillis + 60_000L,
            inviterDeviceKeyId = signed.inviterDeviceKeyId,
            signature = signed.signature,
        )

        assertFalse(FamilyInvitationVerifier.verify(changed, keyPair.public.encoded))
    }

    @Test
    fun rejectsAMalformedSigningKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, "device-owner")

        assertFalse(FamilyInvitationVerifier.verify(signed, ByteArray(8)))
    }

    @Test
    fun roundTripsTheInvitationTextAndKeepsTheSignatureValid() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, "device-owner")

        val text = SignedFamilyInvitationTextCodec.encode(signed)
        val decoded = SignedFamilyInvitationTextCodec.decode(text)

        assertTrue(text.startsWith("FMIV1."))
        assertEquals(signed.invitationId, decoded.invitationId)
        assertEquals(signed.familySpaceId, decoded.familySpaceId)
        assertEquals(signed.role, decoded.role)
        assertEquals(signed.expiresAtEpochMillis, decoded.expiresAtEpochMillis)
        assertEquals(signed.inviterDeviceKeyId, decoded.inviterDeviceKeyId)
        assertTrue(FamilyInvitationVerifier.verify(decoded, keyPair.public.encoded))
    }

    @Test
    fun rejectsPaddedOrTruncatedInvitationText() {
        runBlocking {
            val keyPair = generateP256KeyPair()
            val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
                .sign(invitation, "device-owner")
            val text = SignedFamilyInvitationTextCodec.encode(signed)

            assertThrows(IllegalArgumentException::class.java) {
                SignedFamilyInvitationTextCodec.decode(text + "=")
            }
            // Truncation can surface as an unusable length field or a short read.
            assertThrows(Exception::class.java) {
                SignedFamilyInvitationTextCodec.decode(text.substring(0, text.length - 8))
            }
            assertThrows(IllegalArgumentException::class.java) {
                SignedFamilyInvitationTextCodec.decode("FMIV2.AAAA")
            }
        }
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
