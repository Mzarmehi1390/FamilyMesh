package com.familymesh.core.crypto

import com.familymesh.core.identity.DeviceMessageSigner
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgreementKeyBindingTest {

    private val agreementKeyBytes = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x33.toByte()
    }
    private val agreementKey = DeviceAgreementPublicKey(
        keyId = AgreementKeyFingerprint.fromEncodedAgreementKey(agreementKeyBytes),
        agreementPublicKeyBytes = agreementKeyBytes,
        createdAtEpochMillis = 100L,
    )

    @Test
    fun verifiesABindingSignedByTheDeviceKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val binding = AgreementKeyBindingIssuer(TestSigner(keyPair.private)).bind(
            deviceKeyId = "device-a",
            agreementKey = agreementKey,
            createdAtEpochMillis = 200L,
        )

        assertTrue(
            AgreementKeyBindingVerifier.verify(
                binding,
                deviceSigningPublicKeyBytes = keyPair.public.encoded,
            )
        )
    }

    @Test
    fun rejectsABindingFromAnotherSigningKey() = runBlocking {
        val signer = generateP256KeyPair()
        val other = generateP256KeyPair()
        val binding = AgreementKeyBindingIssuer(TestSigner(signer.private)).bind(
            deviceKeyId = "device-a",
            agreementKey = agreementKey,
            createdAtEpochMillis = 200L,
        )

        assertFalse(AgreementKeyBindingVerifier.verify(binding, other.public.encoded))
    }

    @Test
    fun rejectsAChangedAgreementKeyId() = runBlocking {
        val keyPair = generateP256KeyPair()
        val binding = AgreementKeyBindingIssuer(TestSigner(keyPair.private)).bind(
            deviceKeyId = "device-a",
            agreementKey = agreementKey,
            createdAtEpochMillis = 200L,
        )
        val changed = SignedAgreementKeyBinding(
            deviceKeyId = binding.deviceKeyId,
            agreementKeyId = AgreementKeyFingerprint.fromEncodedAgreementKey(ByteArray(65) { 0x44.toByte() }),
            agreementPublicKeyBytes = binding.agreementPublicKeyBytes,
            createdAtEpochMillis = binding.createdAtEpochMillis,
            signature = binding.signature,
        )

        assertFalse(AgreementKeyBindingVerifier.verify(changed, keyPair.public.encoded))
    }

    @Test
    fun rejectsMalformedSigningKey() = runBlocking {
        val keyPair = generateP256KeyPair()
        val binding = AgreementKeyBindingIssuer(TestSigner(keyPair.private)).bind(
            deviceKeyId = "device-a",
            agreementKey = agreementKey,
            createdAtEpochMillis = 200L,
        )

        assertFalse(AgreementKeyBindingVerifier.verify(binding, ByteArray(12)))
    }

    @Test
    fun namesTheAgreementKeyByItsFingerprint() {
        assertEquals(agreementKey.keyId, AgreementKeyFingerprint.fromEncodedAgreementKey(agreementKeyBytes))
        assertNotEquals(
            agreementKey.keyId,
            AgreementKeyFingerprint.fromEncodedAgreementKey(ByteArray(65) { 0x55.toByte() }),
        )
    }

    @Test
    fun sharesTheBindingThroughABoundedTextEnvelope() = runBlocking {
        val keyPair = generateP256KeyPair()
        val binding = AgreementKeyBindingIssuer(TestSigner(keyPair.private)).bind(
            deviceKeyId = "device-a",
            agreementKey = agreementKey,
            createdAtEpochMillis = 200L,
        )

        val text = AgreementKeyBindingTextCodec.encode(binding)
        val decoded = AgreementKeyBindingTextCodec.decode(text)

        assertTrue(text.startsWith("FMAB1."))
        assertEquals(binding.deviceKeyId, decoded.deviceKeyId)
        assertEquals(binding.agreementKeyId, decoded.agreementKeyId)
        assertTrue(binding.agreementPublicKeyBytes.contentEquals(decoded.agreementPublicKeyBytes))
        assertEquals(binding.createdAtEpochMillis, decoded.createdAtEpochMillis)
        assertTrue(
            AgreementKeyBindingVerifier.verify(decoded, keyPair.public.encoded)
        )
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
