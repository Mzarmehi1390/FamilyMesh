package com.familymesh.core.crypto

import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.P256PublicKeyParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.Signature
import java.util.Base64

/**
 * One device-removal notice signed by the family's initial owner.
 *
 * The notice names the family, the removal, and the device key that must no
 * longer be accepted. It carries the owner's signing public key, the way an
 * invitation carries the inviter's key, so a device that already pinned that
 * owner can check the pair and the signature without fetching anything else.
 *
 * The notice is not a distributed revocation ledger. It is a statement a
 * reachable device applies to its own records; a device that never receives it
 * keeps its old records, and the removed device is not prevented from holding
 * the data it already had.
 */
class SignedDeviceRemovalNotice(
    val familySpaceId: String,
    val removalId: String,
    val removedDeviceKeyId: String,
    val ownerDeviceKeyId: String,
    val issuedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    ownerSigningPublicKeyBytes: ByteArray,
    signature: ByteArray,
) {
    private val publicKeyValue = ownerSigningPublicKeyBytes.copyOf()
    private val signatureValue = signature.copyOf()

    val ownerSigningPublicKeyBytes: ByteArray get() = publicKeyValue.copyOf()
    val signature: ByteArray get() = signatureValue.copyOf()

    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(removalId.isNotBlank() && removalId.length <= MAX_IDENTIFIER_LENGTH) {
            "Removal ID is empty or too long."
        }
        require(removedDeviceKeyId.isNotBlank() &&
            removedDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Removed device key ID is empty or too long." }
        require(ownerDeviceKeyId.isNotBlank() && ownerDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH) {
            "Owner device key ID is empty or too long."
        }
        require(removedDeviceKeyId != ownerDeviceKeyId) {
            "The initial owner cannot be the removed device."
        }
        require(issuedAtEpochMillis >= 0L) { "Issue time must not be negative." }
        require(expiresAtEpochMillis > issuedAtEpochMillis) {
            "Notice expiry must be after its issue time."
        }
        require(publicKeyValue.isNotEmpty() && publicKeyValue.size <= MAX_PUBLIC_KEY_BYTES) {
            "Owner public key is empty or too large."
        }
        require(signatureValue.isNotEmpty() && signatureValue.size <= MAX_SIGNATURE_BYTES) {
            "Notice signature is empty or too large."
        }
    }

    /** Fingerprint of the embedded owner key, which must equal the claimed owner device key ID. */
    fun ownerKeyFingerprint(): String =
        DeviceKeyFingerprint.fromEncodedPublicKey(publicKeyValue)

    internal fun signingBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeField(familySpaceId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(removalId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(removedDeviceKeyId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(ownerDeviceKeyId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeLong(issuedAtEpochMillis)
            data.writeLong(expiresAtEpochMillis)
            data.writeField(publicKeyValue, MAX_PUBLIC_KEY_BYTES)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_PUBLIC_KEY_BYTES = 512
        const val MAX_SIGNATURE_BYTES = 256
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:device-removal:v1\u0000".toByteArray(Charsets.UTF_8)
    }
}

/** Signs one removal notice with the initial owner's device key. */
class DeviceRemovalNoticeSigner(private val messageSigner: DeviceMessageSigner) {
    suspend fun sign(
        familySpaceId: String,
        removalId: String,
        removedDeviceKeyId: String,
        ownerIdentity: DevicePublicIdentity,
        issuedAtEpochMillis: Long,
        expiresAtEpochMillis: Long,
    ): SignedDeviceRemovalNotice {
        require(
            DeviceKeyFingerprint.fromEncodedPublicKey(ownerIdentity.publicKeyBytes) ==
                ownerIdentity.keyId
        ) { "Owner public-key fingerprint is invalid." }
        val unsigned = SignedDeviceRemovalNotice(
            familySpaceId = familySpaceId,
            removalId = removalId,
            removedDeviceKeyId = removedDeviceKeyId,
            ownerDeviceKeyId = ownerIdentity.keyId,
            issuedAtEpochMillis = issuedAtEpochMillis,
            expiresAtEpochMillis = expiresAtEpochMillis,
            ownerSigningPublicKeyBytes = ownerIdentity.publicKeyBytes,
            signature = byteArrayOf(1),
        )
        return SignedDeviceRemovalNotice(
            familySpaceId = unsigned.familySpaceId,
            removalId = unsigned.removalId,
            removedDeviceKeyId = unsigned.removedDeviceKeyId,
            ownerDeviceKeyId = unsigned.ownerDeviceKeyId,
            issuedAtEpochMillis = unsigned.issuedAtEpochMillis,
            expiresAtEpochMillis = unsigned.expiresAtEpochMillis,
            ownerSigningPublicKeyBytes = unsigned.ownerSigningPublicKeyBytes,
            signature = messageSigner.sign(unsigned.signingBytes()),
        )
    }
}

/**
 * Verification of a removal notice.
 *
 * [verifySelfConsistent] checks only the text: the embedded key must match the
 * claimed owner device key ID and the signature must hold. [verify] additionally
 * requires that key to equal the owner this device already pinned. Neither
 * decides whether the owner may remove: that is the caller's pin, and
 * `DeviceRemovalService` re-checks authority on its own.
 */
object DeviceRemovalNoticeVerifier {
    fun verifySelfConsistent(notice: SignedDeviceRemovalNotice): Boolean {
        return try {
            if (notice.ownerKeyFingerprint() != notice.ownerDeviceKeyId) {
                return false
            }
            val publicKey = P256PublicKeyParser.decode(notice.ownerSigningPublicKeyBytes)
                ?: return false
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(publicKey)
                update(notice.signingBytes())
                verify(notice.signature)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun verify(
        notice: SignedDeviceRemovalNotice,
        trustedOwnerSigningPublicKeyBytes: ByteArray,
    ): Boolean {
        return try {
            if (!verifySelfConsistent(notice)) return false
            DeviceKeyFingerprint.fromEncodedPublicKey(trustedOwnerSigningPublicKeyBytes) ==
                notice.ownerKeyFingerprint()
        } catch (_: Exception) {
            false
        }
    }

    /** Whether the notice may still be applied at [nowEpochMillis]. */
    fun isInsideWindow(notice: SignedDeviceRemovalNotice, nowEpochMillis: Long): Boolean {
        if (notice.familySpaceId.isBlank()) return false
        return nowEpochMillis >= 0L &&
            nowEpochMillis >= notice.issuedAtEpochMillis &&
            nowEpochMillis < notice.expiresAtEpochMillis
    }
}

/**
 * Bounded, versioned `FMRM1.` text envelope for one signed removal notice.
 *
 * The text is not encrypted and carries only identifiers, times, and the
 * owner's public key. It is normally sent sealed to each remaining device, but
 * it can also be carried by hand, so the envelope stands alone.
 */
object SignedDeviceRemovalNoticeTextCodec {
    private const val PREFIX = "FMRM1."
    private const val MAX_TEXT_LENGTH = 4000
    private const val MAX_PAYLOAD_BYTES = 2048

    fun encode(notice: SignedDeviceRemovalNotice): String {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(SignedDeviceRemovalNotice.VERSION)
            output.writeField(
                notice.familySpaceId.toByteArray(Charsets.UTF_8),
                SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                notice.removalId.toByteArray(Charsets.UTF_8),
                SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                notice.removedDeviceKeyId.toByteArray(Charsets.UTF_8),
                SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                notice.ownerDeviceKeyId.toByteArray(Charsets.UTF_8),
                SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH,
            )
            output.writeLong(notice.issuedAtEpochMillis)
            output.writeLong(notice.expiresAtEpochMillis)
            output.writeField(
                notice.ownerSigningPublicKeyBytes,
                SignedDeviceRemovalNotice.MAX_PUBLIC_KEY_BYTES,
            )
            output.writeField(notice.signature, SignedDeviceRemovalNotice.MAX_SIGNATURE_BYTES)
        }
        val payload = bytes.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Removal notice is too large." }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload)
    }

    fun decode(text: String): SignedDeviceRemovalNotice {
        require(text.length <= MAX_TEXT_LENGTH) { "Removal notice text is too long." }
        require(text.startsWith(PREFIX)) { "Unsupported removal notice format." }
        val payloadText = text.substring(PREFIX.length)
        require(payloadText.isNotEmpty()) { "Removal notice is empty." }
        val payload = try {
            com.familymesh.core.identity.CanonicalBase64Url.decode(payloadText)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Removal notice is not valid Base64URL.")
        }
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Removal notice payload is outside the supported range."
        }

        val input = DataInputStream(ByteArrayInputStream(payload))
        require(input.readInt() == SignedDeviceRemovalNotice.VERSION) {
            "Unsupported removal notice version."
        }
        val familySpaceId = input.readText(SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH)
        val removalId = input.readText(SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH)
        val removedDeviceKeyId = input.readText(SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH)
        val ownerDeviceKeyId = input.readText(SignedDeviceRemovalNotice.MAX_IDENTIFIER_LENGTH)
        val issuedAt = input.readLong()
        val expiresAt = input.readLong()
        val publicKey = input.readField(SignedDeviceRemovalNotice.MAX_PUBLIC_KEY_BYTES)
        val signature = input.readField(SignedDeviceRemovalNotice.MAX_SIGNATURE_BYTES)
        require(input.available() == 0) { "Removal notice contains trailing data." }

        return SignedDeviceRemovalNotice(
            familySpaceId = familySpaceId,
            removalId = removalId,
            removedDeviceKeyId = removedDeviceKeyId,
            ownerDeviceKeyId = ownerDeviceKeyId,
            issuedAtEpochMillis = issuedAt,
            expiresAtEpochMillis = expiresAt,
            ownerSigningPublicKeyBytes = publicKey,
            signature = signature,
        )
    }

    private fun DataInputStream.readText(maxBytes: Int): String {
        val bytes = readField(maxBytes)
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
            .also { require(it.isNotBlank()) { "Notice field must not be blank." } }
    }

    private fun DataInputStream.readField(maxBytes: Int): ByteArray {
        val length = readInt()
        require(length in 1..maxBytes) { "Invalid notice field length." }
        val bytes = ByteArray(length)
        readFully(bytes)
        return bytes
    }
}

private fun DataOutputStream.writeField(value: ByteArray, maxBytes: Int) {
    require(value.isNotEmpty() && value.size <= maxBytes) {
        "Field is empty or too large."
    }
    writeInt(value.size)
    write(value)
}
