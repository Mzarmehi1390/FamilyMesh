package com.familymesh.core.crypto

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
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
 * One invitation signed by the inviting device, carrying the inviter's signing
 * public key.
 *
 * The key travels with the offer because a device that wants to join a family
 * has none of that family's records yet. The key is bound to the claimed
 * device key ID by its fingerprint, and the signature covers both, so the pair
 * cannot be swapped. The pair is still untrusted until the receiver confirms
 * the fingerprint out of band (ADR 0022).
 */
class SignedFamilyInvitation(
    val invitationId: String,
    val familySpaceId: String,
    val role: FamilyRole,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val inviterDeviceKeyId: String,
    inviterSigningPublicKeyBytes: ByteArray,
    signature: ByteArray,
) {
    private val publicKeyValue = inviterSigningPublicKeyBytes.copyOf()
    private val signatureValue = signature.copyOf()

    val inviterSigningPublicKeyBytes: ByteArray get() = publicKeyValue.copyOf()
    val signature: ByteArray get() = signatureValue.copyOf()

    init {
        require(invitationId.isNotBlank() && invitationId.length <= MAX_IDENTIFIER_LENGTH) {
            "Invitation ID is empty or too long."
        }
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(createdAtEpochMillis >= 0L) { "Creation time must not be negative." }
        require(expiresAtEpochMillis > createdAtEpochMillis) {
            "Invitation expiry must be after its creation."
        }
        require(inviterDeviceKeyId.isNotBlank() &&
            inviterDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Inviter device key ID is empty or too long." }
        require(publicKeyValue.isNotEmpty() && publicKeyValue.size <= MAX_PUBLIC_KEY_BYTES) {
            "Inviter public key is empty or too large."
        }
        require(signatureValue.isNotEmpty() && signatureValue.size <= MAX_SIGNATURE_BYTES) {
            "Invitation signature is empty or too large."
        }
    }

    /** The unsigned invitation this signature covers. */
    fun toInvitation(): FamilyInvitation = FamilyInvitation(
        id = invitationId,
        familySpaceId = familySpaceId,
        role = role,
        createdAtEpochMillis = createdAtEpochMillis,
        expiresAtEpochMillis = expiresAtEpochMillis,
    )

    /** Fingerprint of the embedded inviter key, for out-of-band confirmation. */
    fun inviterKeyFingerprint(): String =
        DeviceKeyFingerprint.fromEncodedPublicKey(publicKeyValue)

    internal fun signingBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeField(invitationId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(familySpaceId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(role.name.toByteArray(Charsets.UTF_8), MAX_ROLE_NAME_BYTES)
            data.writeLong(createdAtEpochMillis)
            data.writeLong(expiresAtEpochMillis)
            data.writeField(inviterDeviceKeyId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(publicKeyValue, MAX_PUBLIC_KEY_BYTES)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_ROLE_NAME_BYTES = 16
        const val MAX_PUBLIC_KEY_BYTES = 512
        const val MAX_SIGNATURE_BYTES = 256
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:invitation:v1\u0000".toByteArray(Charsets.UTF_8)
    }
}

/** Signs a locally created invitation with the inviting device identity. */
class FamilyInvitationSigner(private val messageSigner: DeviceMessageSigner) {
    suspend fun sign(
        invitation: FamilyInvitation,
        inviterIdentity: DevicePublicIdentity,
    ): SignedFamilyInvitation {
        require(
            DeviceKeyFingerprint.fromEncodedPublicKey(inviterIdentity.publicKeyBytes) ==
                inviterIdentity.keyId
        ) { "Inviter public-key fingerprint is invalid." }
        val unsigned = SignedFamilyInvitation(
            invitationId = invitation.id,
            familySpaceId = invitation.familySpaceId,
            role = invitation.role,
            createdAtEpochMillis = invitation.createdAtEpochMillis,
            expiresAtEpochMillis = invitation.expiresAtEpochMillis,
            inviterDeviceKeyId = inviterIdentity.keyId,
            inviterSigningPublicKeyBytes = inviterIdentity.publicKeyBytes,
            signature = byteArrayOf(1),
        )
        return SignedFamilyInvitation(
            invitationId = unsigned.invitationId,
            familySpaceId = unsigned.familySpaceId,
            role = unsigned.role,
            createdAtEpochMillis = unsigned.createdAtEpochMillis,
            expiresAtEpochMillis = unsigned.expiresAtEpochMillis,
            inviterDeviceKeyId = unsigned.inviterDeviceKeyId,
            inviterSigningPublicKeyBytes = unsigned.inviterSigningPublicKeyBytes,
            signature = messageSigner.sign(unsigned.signingBytes()),
        )
    }
}

/**
 * Verification of an invitation.
 *
 * [verifySelfConsistent] is what a device without any family record can check:
 * the embedded key matches the claimed device key ID and the signature holds.
 * [verify] additionally requires the embedded key to equal a key the caller
 * already trusts. Neither proves current membership or authority to invite.
 */
object FamilyInvitationVerifier {
    fun verifySelfConsistent(invitation: SignedFamilyInvitation): Boolean {
        return try {
            if (invitation.inviterKeyFingerprint() != invitation.inviterDeviceKeyId) {
                return false
            }
            val publicKey = P256PublicKeyParser.decode(
                invitation.inviterSigningPublicKeyBytes
            ) ?: return false
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(publicKey)
                update(invitation.signingBytes())
                verify(invitation.signature)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun verify(
        invitation: SignedFamilyInvitation,
        trustedInviterSigningPublicKeyBytes: ByteArray,
    ): Boolean {
        return try {
            if (!verifySelfConsistent(invitation)) return false
            val trustedFingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(
                trustedInviterSigningPublicKeyBytes
            )
            trustedFingerprint == invitation.inviterKeyFingerprint()
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Bounded, versioned `FMIV1.` text envelope for one signed invitation.
 *
 * The text is not encrypted and is a bearer offer: anyone who obtains it can
 * attempt redemption while it is valid, which the UI must state. The receiver
 * must confirm the embedded key fingerprint out of band before relying on it.
 */
object SignedFamilyInvitationTextCodec {
    private const val PREFIX = "FMIV1."
    private const val MAX_TEXT_LENGTH = 4000
    private const val MAX_PAYLOAD_BYTES = 3072

    fun encode(invitation: SignedFamilyInvitation): String {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(SignedFamilyInvitation.VERSION)
            output.writeField(
                invitation.invitationId.toByteArray(Charsets.UTF_8),
                SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                invitation.familySpaceId.toByteArray(Charsets.UTF_8),
                SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                invitation.role.name.toByteArray(Charsets.UTF_8),
                SignedFamilyInvitation.MAX_ROLE_NAME_BYTES,
            )
            output.writeLong(invitation.createdAtEpochMillis)
            output.writeLong(invitation.expiresAtEpochMillis)
            output.writeField(
                invitation.inviterDeviceKeyId.toByteArray(Charsets.UTF_8),
                SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                invitation.inviterSigningPublicKeyBytes,
                SignedFamilyInvitation.MAX_PUBLIC_KEY_BYTES,
            )
            output.writeField(
                invitation.signature,
                SignedFamilyInvitation.MAX_SIGNATURE_BYTES,
            )
        }
        val payload = bytes.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Invitation is too large." }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload)
    }

    fun decode(text: String): SignedFamilyInvitation {
        require(text.length <= MAX_TEXT_LENGTH) { "Invitation text is too long." }
        require(text.startsWith(PREFIX)) { "Unsupported invitation format." }
        val payloadText = text.substring(PREFIX.length)
        require(payloadText.isNotEmpty()) { "Invitation is empty." }
        val payload = try {
            com.familymesh.core.identity.CanonicalBase64Url.decode(payloadText)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Invitation is not valid Base64URL.")
        }
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Invitation payload is outside the supported range."
        }

        val input = DataInputStream(ByteArrayInputStream(payload))
        require(input.readInt() == SignedFamilyInvitation.VERSION) {
            "Unsupported invitation version."
        }
        val invitationId = input.readTextField(SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH)
        val familySpaceId = input.readTextField(SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH)
        val roleName = input.readTextField(SignedFamilyInvitation.MAX_ROLE_NAME_BYTES)
        val role = try {
            FamilyRole.valueOf(roleName)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Unknown invitation role.")
        }
        val createdAt = input.readLong()
        val expiresAt = input.readLong()
        val inviterDeviceKeyId = input.readTextField(SignedFamilyInvitation.MAX_IDENTIFIER_LENGTH)
        val publicKey = input.readField(SignedFamilyInvitation.MAX_PUBLIC_KEY_BYTES)
        val signature = input.readField(SignedFamilyInvitation.MAX_SIGNATURE_BYTES)
        require(input.available() == 0) { "Invitation contains trailing data." }

        return SignedFamilyInvitation(
            invitationId = invitationId,
            familySpaceId = familySpaceId,
            role = role,
            createdAtEpochMillis = createdAt,
            expiresAtEpochMillis = expiresAt,
            inviterDeviceKeyId = inviterDeviceKeyId,
            inviterSigningPublicKeyBytes = publicKey,
            signature = signature,
        )
    }

    private fun DataInputStream.readTextField(maxBytes: Int): String {
        val bytes = readField(maxBytes)
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
            .also { require(it.isNotBlank()) { "Text field must not be blank." } }
    }

    private fun DataInputStream.readField(maxBytes: Int): ByteArray {
        val length = readInt()
        require(length in 1..maxBytes) { "Invalid field length." }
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
