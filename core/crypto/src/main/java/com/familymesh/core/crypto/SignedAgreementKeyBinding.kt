package com.familymesh.core.crypto

import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.P256PublicKeyParser
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.security.Signature

/**
 * Device-signed binding between one device signing identity and one P-256 ECDH
 * agreement key.
 *
 * A conversation partner needs the agreement key of the other device before it
 * can derive a content key. The binding makes that key attributable: the
 * signature can only be produced by the private signing key that produced the
 * authenticated-device record. The binding does not by itself prove current
 * family membership and does not approve enrollment.
 */
class SignedAgreementKeyBinding(
    val deviceKeyId: String,
    val agreementKeyId: String,
    agreementPublicKeyBytes: ByteArray,
    val createdAtEpochMillis: Long,
    signature: ByteArray,
) {
    private val publicKeyValue = agreementPublicKeyBytes.copyOf()
    private val signatureValue = signature.copyOf()

    val agreementPublicKeyBytes: ByteArray get() = publicKeyValue.copyOf()
    val signature: ByteArray get() = signatureValue.copyOf()

    init {
        require(deviceKeyId.isNotBlank() && deviceKeyId.length <= MAX_KEY_ID_LENGTH) {
            "Device key ID is empty or too long."
        }
        require(agreementKeyId.isNotBlank() && agreementKeyId.length <= MAX_KEY_ID_LENGTH) {
            "Agreement key ID is empty or too long."
        }
        require(publicKeyValue.isNotEmpty() && publicKeyValue.size <= MAX_AGREEMENT_KEY_BYTES) {
            "Agreement public key is empty or too large."
        }
        require(createdAtEpochMillis >= 0L) { "Creation timestamp must not be negative." }
        require(signatureValue.isNotEmpty() && signatureValue.size <= MAX_SIGNATURE_BYTES) {
            "Binding signature is empty or too large."
        }
    }

    internal fun signingBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeUtf8(deviceKeyId, MAX_KEY_ID_LENGTH)
            data.writeUtf8(agreementKeyId, MAX_KEY_ID_LENGTH)
            data.writeBounded(publicKeyValue, MAX_AGREEMENT_KEY_BYTES)
            data.writeLong(createdAtEpochMillis)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_KEY_ID_LENGTH = 128
        const val MAX_AGREEMENT_KEY_BYTES = 512
        const val MAX_SIGNATURE_BYTES = 256
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:agreement-key-binding:v1\u0000".toByteArray(Charsets.UTF_8)
    }
}

/** Issues the binding with the existing device signing key. */
class AgreementKeyBindingIssuer(private val messageSigner: DeviceMessageSigner) {
    suspend fun bind(
        deviceKeyId: String,
        agreementKey: DeviceAgreementPublicKey,
        createdAtEpochMillis: Long,
    ): SignedAgreementKeyBinding {
        require(deviceKeyId.isNotBlank()) { "Device key ID must not be blank." }
        require(createdAtEpochMillis >= agreementKey.createdAtEpochMillis) {
            "Binding cannot predate the agreement key."
        }
        val unsigned = SignedAgreementKeyBinding(
            deviceKeyId = deviceKeyId,
            agreementKeyId = agreementKey.keyId,
            agreementPublicKeyBytes = agreementKey.agreementPublicKeyBytes,
            createdAtEpochMillis = createdAtEpochMillis,
            signature = byteArrayOf(1),
        )
        return SignedAgreementKeyBinding(
            deviceKeyId = deviceKeyId,
            agreementKeyId = agreementKey.keyId,
            agreementPublicKeyBytes = agreementKey.agreementPublicKeyBytes,
            createdAtEpochMillis = createdAtEpochMillis,
            signature = messageSigner.sign(unsigned.signingBytes()),
        )
    }
}

/**
 * Verifies a binding against the signing public key of the matching
 * authenticated device record. Any malformed input returns false.
 */
object AgreementKeyBindingVerifier {
    fun verify(
        binding: SignedAgreementKeyBinding,
        deviceSigningPublicKeyBytes: ByteArray,
    ): Boolean {
        return try {
            if (AgreementKeyFingerprint.fromEncodedAgreementKey(binding.agreementPublicKeyBytes) !=
                binding.agreementKeyId
            ) {
                false
            } else {
                val signingPublicKey = P256PublicKeyParser.decode(deviceSigningPublicKeyBytes)
                    ?: return false
                Signature.getInstance("SHA256withECDSA").run {
                    initVerify(signingPublicKey)
                    update(binding.signingBytes())
                    verify(binding.signature)
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}

private fun DataOutputStream.writeUtf8(value: String, maxBytes: Int) {
    writeBounded(value.toByteArray(Charsets.UTF_8), maxBytes)
}

private fun DataOutputStream.writeBounded(value: ByteArray, maxBytes: Int) {
    require(value.isNotEmpty() && value.size <= maxBytes)
    writeInt(value.size)
    write(value)
}


/**
 * Bounded, versioned `FMAB1.` text envelope for sharing one signed
 * agreement-key binding out of band.
 *
 * The receiving device must still verify the binding against the signing
 * public key of the matching authenticated-device record; the envelope is not
 * encrypted, is not a transport, and does not approve membership.
 */
object AgreementKeyBindingTextCodec {
    private const val PREFIX = "FMAB1."
    private const val MAX_TEXT_LENGTH = 4000
    private const val MAX_PAYLOAD_BYTES = 2048

    fun encode(binding: SignedAgreementKeyBinding): String {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(SignedAgreementKeyBinding.VERSION)
            output.writeUtf8(binding.deviceKeyId, SignedAgreementKeyBinding.MAX_KEY_ID_LENGTH)
            output.writeUtf8(binding.agreementKeyId, SignedAgreementKeyBinding.MAX_KEY_ID_LENGTH)
            output.writeBounded(
                binding.agreementPublicKeyBytes,
                SignedAgreementKeyBinding.MAX_AGREEMENT_KEY_BYTES,
            )
            output.writeLong(binding.createdAtEpochMillis)
            output.writeBounded(binding.signature, SignedAgreementKeyBinding.MAX_SIGNATURE_BYTES)
        }
        val payload = bytes.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Agreement key binding is too large." }
        return PREFIX + java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payload)
    }

    fun decode(text: String): SignedAgreementKeyBinding {
        require(text.length <= MAX_TEXT_LENGTH && text.startsWith(PREFIX)) {
            "Unsupported or oversized agreement key binding."
        }
        val payloadText = text.removePrefix(PREFIX)
        require(payloadText.isNotEmpty()) { "Agreement key binding is empty." }
        val payload = com.familymesh.core.identity.CanonicalBase64Url.decode(payloadText)
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Agreement key binding payload is outside the supported range."
        }

        val input = java.io.DataInputStream(java.io.ByteArrayInputStream(payload))
        require(input.readInt() == SignedAgreementKeyBinding.VERSION) {
            "Unsupported agreement key binding version."
        }
        val deviceKeyId = input.readText(SignedAgreementKeyBinding.MAX_KEY_ID_LENGTH)
        val agreementKeyId = input.readText(SignedAgreementKeyBinding.MAX_KEY_ID_LENGTH)
        val publicKey = input.readField(SignedAgreementKeyBinding.MAX_AGREEMENT_KEY_BYTES)
        val createdAt = input.readLong()
        val signature = input.readField(SignedAgreementKeyBinding.MAX_SIGNATURE_BYTES)
        require(input.available() == 0) { "Agreement key binding contains trailing data." }

        return SignedAgreementKeyBinding(
            deviceKeyId = deviceKeyId,
            agreementKeyId = agreementKeyId,
            agreementPublicKeyBytes = publicKey,
            createdAtEpochMillis = createdAt,
            signature = signature,
        )
    }

    private fun java.io.DataInputStream.readText(maxBytes: Int): String {
        val bytes = readField(maxBytes)
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes))
            .toString()
            .also { require(it.isNotBlank()) { "Text field must not be blank." } }
    }

    private fun java.io.DataInputStream.readField(maxBytes: Int): ByteArray {
        val length = readInt()
        require(length in 1..maxBytes) { "Invalid field length." }
        val bytes = ByteArray(length)
        readFully(bytes)
        return bytes
    }
}
