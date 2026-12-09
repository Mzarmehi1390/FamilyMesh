package com.familymesh.core.crypto

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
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
    fun carriesTheInviterKeyAndVerifiesWithoutAnyFamilyRecord() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))

        assertTrue(FamilyInvitationVerifier.verifySelfConsistent(signed))
        assertEquals(identity(keyPair).keyId, signed.inviterDeviceKeyId)
        assertEquals(
            DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded),
            signed.inviterKeyFingerprint(),
        )
        assertTrue(FamilyInvitationVerifier.verify(signed, keyPair.public.encoded))
    }

    @Test
    fun rejectsATrustedKeyThatDiffersFromTheEmbeddedKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val other = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))

        assertFalse(FamilyInvitationVerifier.verify(signed, other.public.encoded))
    }

    @Test
    fun rejectsAKeyThatDoesNotMatchItsDeviceKeyId() = runBlocking {
        val keyPair = generateP256KeyPair()
        val other = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))
        val swapped = SignedFamilyInvitation(
            invitationId = signed.invitationId,
            familySpaceId = signed.familySpaceId,
            role = signed.role,
            createdAtEpochMillis = signed.createdAtEpochMillis,
            expiresAtEpochMillis = signed.expiresAtEpochMillis,
            inviterDeviceKeyId = signed.inviterDeviceKeyId,
            inviterSigningPublicKeyBytes = other.public.encoded,
            signature = signed.signature,
        )

        assertFalse(FamilyInvitationVerifier.verifySelfConsistent(swapped))
    }

    @Test
    fun rejectsAChangedValidityWindow() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))
        val changed = SignedFamilyInvitation(
            invitationId = signed.invitationId,
            familySpaceId = signed.familySpaceId,
            role = signed.role,
            createdAtEpochMillis = signed.createdAtEpochMillis,
            expiresAtEpochMillis = signed.expiresAtEpochMillis + 60_000L,
            inviterDeviceKeyId = signed.inviterDeviceKeyId,
            inviterSigningPublicKeyBytes = signed.inviterSigningPublicKeyBytes,
            signature = signed.signature,
        )

        assertFalse(FamilyInvitationVerifier.verifySelfConsistent(changed))
    }

    @Test
    fun rejectsAMalformedEmbeddedKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))
        val malformed = SignedFamilyInvitation(
            invitationId = signed.invitationId,
            familySpaceId = signed.familySpaceId,
            role = signed.role,
            createdAtEpochMillis = signed.createdAtEpochMillis,
            expiresAtEpochMillis = signed.expiresAtEpochMillis,
            inviterDeviceKeyId = signed.inviterDeviceKeyId,
            inviterSigningPublicKeyBytes = ByteArray(8),
            signature = signed.signature,
        )

        assertFalse(FamilyInvitationVerifier.verifySelfConsistent(malformed))
    }

    @Test
    fun roundTripsTheInvitationTextAndKeepsTheSignatureValid() = runBlocking {
        val keyPair = generateP256KeyPair()
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))

        val text = SignedFamilyInvitationTextCodec.encode(signed)
        val decoded = SignedFamilyInvitationTextCodec.decode(text)

        assertTrue(text.startsWith("FMIV1."))
        assertEquals(signed.invitationId, decoded.invitationId)
        assertEquals(signed.familySpaceId, decoded.familySpaceId)
        assertEquals(signed.role, decoded.role)
        assertEquals(signed.expiresAtEpochMillis, decoded.expiresAtEpochMillis)
        assertEquals(signed.inviterDeviceKeyId, decoded.inviterDeviceKeyId)
        assertTrue(
            signed.inviterSigningPublicKeyBytes
                .contentEquals(decoded.inviterSigningPublicKeyBytes)
        )
        assertTrue(FamilyInvitationVerifier.verifySelfConsistent(decoded))
    }

    @Test
    fun rejectsPaddedOrTruncatedInvitationText() {
        runBlocking {
            val keyPair = generateP256KeyPair()
            val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
                .sign(invitation, identity(keyPair))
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

    private fun identity(keyPair: KeyPair) = DevicePublicIdentity(
        keyId = DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded),
        publicKeyBytes = keyPair.public.encoded,
        createdAtEpochMillis = 0L,
    )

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
