package com.familymesh.core.crypto

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MessageCipherSuiteTest {

    private val sharedSecret = ByteArray(32) { index -> (index * 7).toByte() }
    private val agreementKeyBytes = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x21.toByte()
    }
    private val agreementKey = DeviceAgreementPublicKey(
        keyId = AgreementKeyFingerprint.fromEncodedAgreementKey(agreementKeyBytes),
        agreementPublicKeyBytes = agreementKeyBytes,
        createdAtEpochMillis = 10L,
    )
    private val nonceSource = { ByteArray(AesGcmContentCipher.NONCE_LENGTH_BYTES) { 0x3c.toByte() } }

    private fun suite() = MessageCipherSuite(
        agreementKeyManager = FakeAgreementKeyManager(sharedSecret, agreementKey),
        nonceSource = nonceSource,
    )

    @Test
    fun sealsAndOpensContentForThePeerDevice() = runBlocking {
        val plaintext = "شام ساعت هفت آماده است".toByteArray(Charsets.UTF_8)
        val sealed = sealSample(plaintext)

        val opened = suite().open(
            message = sealed,
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            localDeviceKeyId = "device-b",
        )

        assertArrayEquals(plaintext, opened)
        assertEquals("device-a", sealed.senderDeviceKeyId)
    }

    @Test
    fun openingAChangedHeaderFailsAuthentication() {
        val sealed = sealSample()
        val changed = SealedMessage(
            familySpaceId = sealed.familySpaceId,
            senderDeviceKeyId = sealed.senderDeviceKeyId,
            recipientDeviceKeyId = sealed.recipientDeviceKeyId,
            messageId = "message-2",
            sentAtEpochMillis = sealed.sentAtEpochMillis,
            nonce = sealed.nonce,
            ciphertext = sealed.ciphertext,
        )

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            runBlocking { suite().open(changed, agreementKeyBytes, "device-b") }
        }
    }

    @Test
    fun openingAnotherPeersMessageFailsAuthentication() {
        val sealed = sealSample()
        val changed = SealedMessage(
            familySpaceId = sealed.familySpaceId,
            senderDeviceKeyId = "device-c",
            recipientDeviceKeyId = sealed.recipientDeviceKeyId,
            messageId = sealed.messageId,
            sentAtEpochMillis = sealed.sentAtEpochMillis,
            nonce = sealed.nonce,
            ciphertext = sealed.ciphertext,
        )

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            runBlocking { suite().open(changed, agreementKeyBytes, "device-b") }
        }
    }

    @Test
    fun refusesToOpenAMessageAddressedToAnotherDevice() {
        val sealed = sealSample()

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { suite().open(sealed, agreementKeyBytes, "device-c") }
        }
    }

    @Test
    fun refusesEmptyPlaintext() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { sealSample(ByteArray(0)) }
        }
    }

    @Test
    fun sealsAndOpensWithARatchetMessageKey() {
        val key = ByteArray(AesGcmContentCipher.KEY_LENGTH_BYTES) { 0x33.toByte() }
        val envelope = sealWithRatchet(key, counter = 5)

        runBlocking {
            val opened = suite().openWithKey(key, envelope, "device-b")
            assertArrayEquals("متن".toByteArray(Charsets.UTF_8), opened.plaintext)
        }
    }

    @Test
    fun aChangedRatchetCounterFailsAuthentication() {
        val key = ByteArray(AesGcmContentCipher.KEY_LENGTH_BYTES) { 0x33.toByte() }
        val envelope = sealWithRatchet(key, counter = 5)
        val changed = SealedMessage(
            familySpaceId = envelope.familySpaceId,
            senderDeviceKeyId = envelope.senderDeviceKeyId,
            recipientDeviceKeyId = envelope.recipientDeviceKeyId,
            messageId = envelope.messageId,
            sentAtEpochMillis = envelope.sentAtEpochMillis,
            nonce = envelope.nonce,
            ciphertext = envelope.ciphertext,
            contentType = envelope.contentType,
            ratchetCounter = envelope.ratchetCounter + 1,
        )

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            runBlocking { suite().openWithKey(key, changed, "device-b") }
        }
    }

    private fun sealWithRatchet(key: ByteArray, counter: Int): SealedMessage = runBlocking {
        suite().sealWithKey(
            keyBytes = key,
            familySpaceId = "family-1",
            senderDeviceKeyId = "device-a",
            recipientDeviceKeyId = "device-b",
            messageId = "message-ratchet",
            sentAtEpochMillis = 1_760_000_000_000L,
            ratchetCounter = counter,
            plaintext = "متن".toByteArray(Charsets.UTF_8),
        )
    }

    private fun sealSample(
        plaintext: ByteArray = "متن".toByteArray(Charsets.UTF_8),
    ): SealedMessage = runBlocking {
        suite().seal(
            familySpaceId = "family-1",
            senderDeviceKeyId = "device-a",
            recipientDeviceKeyId = "device-b",
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            messageId = "message-1",
            sentAtEpochMillis = 1_760_000_000_000L,
            plaintext = plaintext,
        )
    }

    private class FakeAgreementKeyManager(
        private val sharedSecret: ByteArray,
        private val publicKey: DeviceAgreementPublicKey,
    ) : DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey = publicKey

        override suspend fun createAgreementKey(): DeviceAgreementPublicKey = publicKey

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray {
            require(remoteAgreementPublicKeyBytes.isNotEmpty()) { "Remote key is empty." }
            return sharedSecret
        }
    }
}
