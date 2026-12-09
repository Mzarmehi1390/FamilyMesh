package com.familymesh.core.crypto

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
import org.junit.Assert.assertTrue
import org.junit.Test

class SignedDeviceRemovalNoticeTest {

    private val ownerKeyPair = generateP256KeyPair()
    private val otherKeyPair = generateP256KeyPair()
    private val now = 2_000L

    @Test
    fun verifiesANoticeSignedByItsOwner() {
        val notice = notice()

        assertTrue(DeviceRemovalNoticeVerifier.verifySelfConsistent(notice))
        assertEquals(identity(ownerKeyPair).keyId, notice.ownerKeyFingerprint())
        assertTrue(DeviceRemovalNoticeVerifier.isInsideWindow(notice, now))
    }

    @Test
    fun verifiesAgainstThePinnedOwnerKeyAndRefusesAnotherKey() {
        val notice = notice()

        assertTrue(
            DeviceRemovalNoticeVerifier.verify(notice, ownerKeyPair.public.encoded)
        )
        assertFalse(
            DeviceRemovalNoticeVerifier.verify(notice, otherKeyPair.public.encoded)
        )
    }

    @Test
    fun refusesANoticeWhoseEmbeddedKeyDoesNotMatchItsOwnerKeyId() {
        val notice = notice()
        val swapped = SignedDeviceRemovalNotice(
            familySpaceId = notice.familySpaceId,
            removalId = notice.removalId,
            removedDeviceKeyId = notice.removedDeviceKeyId,
            ownerDeviceKeyId = notice.ownerDeviceKeyId,
            issuedAtEpochMillis = notice.issuedAtEpochMillis,
            expiresAtEpochMillis = notice.expiresAtEpochMillis,
            ownerSigningPublicKeyBytes = otherKeyPair.public.encoded,
            signature = notice.signature,
        )

        assertFalse(DeviceRemovalNoticeVerifier.verifySelfConsistent(swapped))
    }

    @Test
    fun refusesAChangedRemovedDevice() {
        val notice = notice()
        val changed = SignedDeviceRemovalNotice(
            familySpaceId = notice.familySpaceId,
            removalId = notice.removalId,
            removedDeviceKeyId = "another-device",
            ownerDeviceKeyId = notice.ownerDeviceKeyId,
            issuedAtEpochMillis = notice.issuedAtEpochMillis,
            expiresAtEpochMillis = notice.expiresAtEpochMillis,
            ownerSigningPublicKeyBytes = notice.ownerSigningPublicKeyBytes,
            signature = notice.signature,
        )

        assertFalse(DeviceRemovalNoticeVerifier.verifySelfConsistent(changed))
    }

    @Test
    fun aNoticeIsOutsideItsWindowBeforeIssueAndAtExpiry() {
        val notice = notice()

        assertFalse(DeviceRemovalNoticeVerifier.isInsideWindow(notice, 999L))
        assertFalse(DeviceRemovalNoticeVerifier.isInsideWindow(notice, 61_000L))
    }

    @Test
    fun refusesANoticeThatRemovesTheOwnerItself() {
        assertThrowsAny {
            SignedDeviceRemovalNotice(
                familySpaceId = "family-1",
                removalId = "removal-1",
                removedDeviceKeyId = identity(ownerKeyPair).keyId,
                ownerDeviceKeyId = identity(ownerKeyPair).keyId,
                issuedAtEpochMillis = 1_000L,
                expiresAtEpochMillis = 61_000L,
                ownerSigningPublicKeyBytes = ownerKeyPair.public.encoded,
                signature = byteArrayOf(1),
            )
        }
    }

    @Test
    fun roundTripsTheNoticeTextAndKeepsTheSignatureValid() {
        val notice = notice()

        val decoded = SignedDeviceRemovalNoticeTextCodec.decode(
            SignedDeviceRemovalNoticeTextCodec.encode(notice)
        )

        assertEquals(notice.removalId, decoded.removalId)
        assertEquals(notice.removedDeviceKeyId, decoded.removedDeviceKeyId)
        assertEquals(notice.ownerDeviceKeyId, decoded.ownerDeviceKeyId)
        assertEquals(notice.expiresAtEpochMillis, decoded.expiresAtEpochMillis)
        assertTrue(DeviceRemovalNoticeVerifier.verifySelfConsistent(decoded))
    }

    @Test
    fun refusesMalformedNoticeText() {
        val text = SignedDeviceRemovalNoticeTextCodec.encode(notice())

        assertThrowsAny { SignedDeviceRemovalNoticeTextCodec.decode(text + "=") }
        assertThrowsAny { SignedDeviceRemovalNoticeTextCodec.decode("FMRM2.AAAA") }
        assertThrowsAny { SignedDeviceRemovalNoticeTextCodec.decode("FMRM1.") }
    }

    private fun assertThrowsAny(block: () -> Unit) {
        try {
            block()
        } catch (_: Exception) {
            return
        }
        throw AssertionError("Expected a refusal.")
    }

    private fun notice(): SignedDeviceRemovalNotice = runBlocking {
        DeviceRemovalNoticeSigner(TestSigner(ownerKeyPair.private)).sign(
            familySpaceId = "family-1",
            removalId = "removal-1",
            removedDeviceKeyId = identity(otherKeyPair).keyId,
            ownerIdentity = identity(ownerKeyPair),
            issuedAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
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
