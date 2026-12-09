package com.familymesh.core.crypto

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.P256PublicKeyParser
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.security.Signature
import java.util.Base64

/**
 * An applicant-signed claim that its enrollment request was invited.
 *
 * The claim carries the exact `FMIV1.` invitation text and the request ID, and
 * the applicant signs both with its device key. It binds the request to one
 * invitation without changing the enrollment request payload, so the owner can
 * check "who invited this device" while the invitation itself stays a
 * statement signed by the invite.
 *
 * It also carries the applicant's signing public key, the way an invitation
 * carries the inviter's key: the owner has the pending request's device key ID
 * but not its key bytes. The key is bound to the claimed device key ID by its
 * fingerprint, and the signature covers both, so neither can be swapped.
 *
 * The claim is not membership and not approval. The owner still verifies the
 * invitation, its window, the invited role, and the inviter's authority.
 */
class SignedInvitationClaim(
    val familySpaceId: String,
    val invitationId: String,
    val requestId: String,
    val applicantDeviceKeyId: String,
    val invitationText: String,
    applicantSigningPublicKeyBytes: ByteArray,
    signature: ByteArray,
) {
    private val publicKeyValue = applicantSigningPublicKeyBytes.copyOf()
    private val signatureValue = signature.copyOf()

    val applicantSigningPublicKeyBytes: ByteArray get() = publicKeyValue.copyOf()
    val signature: ByteArray get() = signatureValue.copyOf()

    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(invitationId.isNotBlank() && invitationId.length <= MAX_IDENTIFIER_LENGTH) {
            "Invitation ID is empty or too long."
        }
        require(requestId.isNotBlank() && requestId.length <= MAX_IDENTIFIER_LENGTH) {
            "Request ID is empty or too long."
        }
        require(applicantDeviceKeyId.isNotBlank() &&
            applicantDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Applicant device key ID is empty or too long." }
        require(invitationText.isNotBlank() && invitationText.length <= MAX_INVITATION_TEXT_LENGTH) {
            "Invitation text is empty or too long."
        }
        require(publicKeyValue.isNotEmpty() && publicKeyValue.size <= MAX_PUBLIC_KEY_BYTES) {
            "Applicant public key is empty or too large."
        }
        require(signatureValue.isNotEmpty() && signatureValue.size <= MAX_SIGNATURE_BYTES) {
            "Claim signature is empty or too large."
        }
    }

    /** Fingerprint of the embedded applicant key, which must equal the claimed device key ID. */
    fun applicantKeyFingerprint(): String =
        DeviceKeyFingerprint.fromEncodedPublicKey(publicKeyValue)

    internal fun signingBytes(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeField(familySpaceId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(invitationId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(requestId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(applicantDeviceKeyId.toByteArray(Charsets.UTF_8), MAX_IDENTIFIER_LENGTH)
            data.writeField(invitationText.toByteArray(Charsets.UTF_8), MAX_INVITATION_TEXT_LENGTH)
            data.writeField(publicKeyValue, MAX_PUBLIC_KEY_BYTES)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_INVITATION_TEXT_LENGTH = 4000
        const val MAX_PUBLIC_KEY_BYTES = 512
        const val MAX_SIGNATURE_BYTES = 256
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:invitation-claim:v1\u0000".toByteArray(Charsets.UTF_8)
    }
}

/** Signs a claim that binds one invitation to one enrollment request. */
class InvitationClaimSigner(private val messageSigner: DeviceMessageSigner) {
    suspend fun sign(
        familySpaceId: String,
        requestId: String,
        applicantIdentity: DevicePublicIdentity,
        invitation: SignedFamilyInvitation,
    ): SignedInvitationClaim {
        require(
            DeviceKeyFingerprint.fromEncodedPublicKey(applicantIdentity.publicKeyBytes) ==
                applicantIdentity.keyId
        ) { "Applicant public-key fingerprint is invalid." }
        val invitationText = SignedFamilyInvitationTextCodec.encode(invitation)
        val unsigned = SignedInvitationClaim(
            familySpaceId = familySpaceId,
            invitationId = invitation.invitationId,
            requestId = requestId,
            applicantDeviceKeyId = applicantIdentity.keyId,
            invitationText = invitationText,
            applicantSigningPublicKeyBytes = applicantIdentity.publicKeyBytes,
            signature = byteArrayOf(1),
        )
        return SignedInvitationClaim(
            familySpaceId = unsigned.familySpaceId,
            invitationId = unsigned.invitationId,
            requestId = unsigned.requestId,
            applicantDeviceKeyId = unsigned.applicantDeviceKeyId,
            invitationText = unsigned.invitationText,
            applicantSigningPublicKeyBytes = unsigned.applicantSigningPublicKeyBytes,
            signature = messageSigner.sign(unsigned.signingBytes()),
        )
    }
}

/** What the owner learns after checking one claim. */
class VerifiedInvitationClaim(
    val familySpaceId: String,
    val invitationId: String,
    val requestId: String,
    val applicantDeviceKeyId: String,
    val role: FamilyRole,
    val expiresAtEpochMillis: Long,
    val inviterDeviceKeyId: String,
    val inviterKeyFingerprint: String,
)

/**
 * Verifies a claim on the owner device.
 *
 * The owner already knows the pending request, so it can require the claim to
 * name that request, its family, its applicant, and its requested role. The
 * applicant key travels with the claim and must match the claimed device key ID,
 * so the signature proves the applicant's binding without the owner holding the
 * applicant's key beforehand. [trustedApplicantSigningPublicKeyBytes] pins that
 * key when the owner already learned it out of band.
 *
 * The invitation is verified as self-consistent; the inviter's authority is a
 * separate `FamilyAuthorizationService` check, because a signature proves who
 * invited, not whether that device may invite.
 */
object InvitationClaimVerifier {
    fun verify(
        claim: SignedInvitationClaim,
        request: com.familymesh.core.common.domain.PendingEnrollmentRequest,
        nowEpochMillis: Long,
        trustedApplicantSigningPublicKeyBytes: ByteArray? = null,
        trustedInviterSigningPublicKeyBytes: ByteArray? = null,
    ): VerifiedInvitationClaim? {
        return try {
            if (claim.familySpaceId != request.familySpaceId ||
                claim.requestId != request.requestId ||
                claim.applicantDeviceKeyId != request.deviceKeyId
            ) {
                return null
            }
            if (claim.applicantKeyFingerprint() != claim.applicantDeviceKeyId) {
                return null
            }
            if (trustedApplicantSigningPublicKeyBytes != null &&
                DeviceKeyFingerprint.fromEncodedPublicKey(trustedApplicantSigningPublicKeyBytes) !=
                claim.applicantDeviceKeyId
            ) {
                return null
            }
            val publicKey = P256PublicKeyParser.decode(claim.applicantSigningPublicKeyBytes)
                ?: return null
            if (!Signature.getInstance("SHA256withECDSA").run {
                    initVerify(publicKey)
                    update(claim.signingBytes())
                    verify(claim.signature)
                }
            ) {
                return null
            }

            val invitation = SignedFamilyInvitationTextCodec.decode(claim.invitationText)
            if (!FamilyInvitationVerifier.verifySelfConsistent(invitation)) return null
            if (trustedInviterSigningPublicKeyBytes != null &&
                !FamilyInvitationVerifier.verify(invitation, trustedInviterSigningPublicKeyBytes)
            ) {
                return null
            }
            if (invitation.invitationId != claim.invitationId ||
                invitation.familySpaceId != request.familySpaceId ||
                invitation.role != request.requestedRole ||
                nowEpochMillis < 0L ||
                nowEpochMillis >= invitation.expiresAtEpochMillis
            ) {
                return null
            }

            VerifiedInvitationClaim(
                familySpaceId = invitation.familySpaceId,
                invitationId = invitation.invitationId,
                requestId = claim.requestId,
                applicantDeviceKeyId = claim.applicantDeviceKeyId,
                role = invitation.role,
                expiresAtEpochMillis = invitation.expiresAtEpochMillis,
                inviterDeviceKeyId = invitation.inviterDeviceKeyId,
                inviterKeyFingerprint = invitation.inviterKeyFingerprint(),
            )
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Bounded, versioned `FMRC1.` text envelope for one signed claim.
 *
 * It embeds the exact invitation text and the applicant's signing key, so the
 * owner verifies the invitation that the applicant actually received and the
 * key that signed the claim. The envelope is not encrypted and is only
 * transferred with the claim, which is signed.
 */
object SignedInvitationClaimTextCodec {
    private const val PREFIX = "FMRC1."
    private const val MAX_TEXT_LENGTH = 20000
    private const val MAX_PAYLOAD_BYTES = 8192

    fun encode(claim: SignedInvitationClaim): String {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(SignedInvitationClaim.VERSION)
            output.writeField(
                claim.familySpaceId.toByteArray(Charsets.UTF_8),
                SignedInvitationClaim.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                claim.invitationId.toByteArray(Charsets.UTF_8),
                SignedInvitationClaim.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                claim.requestId.toByteArray(Charsets.UTF_8),
                SignedInvitationClaim.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                claim.applicantDeviceKeyId.toByteArray(Charsets.UTF_8),
                SignedInvitationClaim.MAX_IDENTIFIER_LENGTH,
            )
            output.writeField(
                claim.invitationText.toByteArray(Charsets.UTF_8),
                SignedInvitationClaim.MAX_INVITATION_TEXT_LENGTH,
            )
            output.writeField(
                claim.applicantSigningPublicKeyBytes,
                SignedInvitationClaim.MAX_PUBLIC_KEY_BYTES,
            )
            output.writeField(claim.signature, SignedInvitationClaim.MAX_SIGNATURE_BYTES)
        }
        val payload = bytes.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Invitation claim is too large." }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload)
    }

    fun decode(text: String): SignedInvitationClaim {
        require(text.length <= MAX_TEXT_LENGTH) { "Invitation claim text is too long." }
        require(text.startsWith(PREFIX)) { "Unsupported invitation claim format." }
        val payloadText = text.substring(PREFIX.length)
        require(payloadText.isNotEmpty()) { "Invitation claim is empty." }
        val payload = try {
            com.familymesh.core.identity.CanonicalBase64Url.decode(payloadText)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Invitation claim is not valid Base64URL.")
        }
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Invitation claim payload is outside the supported range."
        }

        val input = java.io.DataInputStream(java.io.ByteArrayInputStream(payload))
        require(input.readInt() == SignedInvitationClaim.VERSION) {
            "Unsupported invitation claim version."
        }
        val familySpaceId = input.readText(SignedInvitationClaim.MAX_IDENTIFIER_LENGTH)
        val invitationId = input.readText(SignedInvitationClaim.MAX_IDENTIFIER_LENGTH)
        val requestId = input.readText(SignedInvitationClaim.MAX_IDENTIFIER_LENGTH)
        val applicantDeviceKeyId = input.readText(SignedInvitationClaim.MAX_IDENTIFIER_LENGTH)
        val invitationText = input.readText(SignedInvitationClaim.MAX_INVITATION_TEXT_LENGTH)
        val applicantSigningPublicKeyBytes = input.readField(
            SignedInvitationClaim.MAX_PUBLIC_KEY_BYTES
        )
        val signature = input.readField(SignedInvitationClaim.MAX_SIGNATURE_BYTES)
        require(input.available() == 0) { "Invitation claim contains trailing data." }

        return SignedInvitationClaim(
            familySpaceId = familySpaceId,
            invitationId = invitationId,
            requestId = requestId,
            applicantDeviceKeyId = applicantDeviceKeyId,
            invitationText = invitationText,
            applicantSigningPublicKeyBytes = applicantSigningPublicKeyBytes,
            signature = signature,
        )
    }

    private fun java.io.DataInputStream.readText(maxBytes: Int): String {
        val bytes = readField(maxBytes)
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
            .also { require(it.isNotBlank()) { "Claim field must not be blank." } }
    }

    private fun java.io.DataInputStream.readField(maxBytes: Int): ByteArray {
        val length = readInt()
        require(length in 1..maxBytes) { "Invalid claim field length." }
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
