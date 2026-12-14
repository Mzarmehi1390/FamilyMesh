package com.familymesh.core.crypto

import com.familymesh.core.identity.EnrollmentProofTextCodec

/**
 * One pairing code that carries the applicant's whole half of the ceremony.
 *
 * The join code bundles the signed enrollment request (`FMER1.`) with the
 * invitation claim (`FMRC1.`) that says who invited it, so the owner device
 * scans once instead of receiving two artifacts by hand. It carries no new
 * statement of its own: both halves are the exact texts the existing codecs
 * sign and verify, and this object only frames them.
 *
 * The separator is a newline, which Base64URL never contains, so the two
 * texts split unambiguously. Both are decoded on every read, so a bundle with
 * a broken half fails as a whole.
 */
object PairingBundleCodec {
    private const val PREFIX = "FMJOIN1."
    private const val REQUEST_PREFIX = "FMER1."
    private const val CLAIM_PREFIX = "FMRC1."
    private const val SEPARATOR = "\n"
    private const val MAX_TEXT_LENGTH = 24000

    data class ApplicantBundle(
        val requestText: String,
        val claimText: String,
    )

    fun encodeApplicantBundle(requestText: String, claimText: String): String {
        require(requestText.startsWith(REQUEST_PREFIX)) {
            "The request half of a join code must be an FMER1. text."
        }
        require(claimText.startsWith(CLAIM_PREFIX)) {
            "The claim half of a join code must be an FMRC1. text."
        }
        val text = PREFIX + requestText.trim() + SEPARATOR + claimText.trim()
        require(text.length <= MAX_TEXT_LENGTH) { "Join code is too large." }
        return text
    }

    fun decodeApplicantBundle(text: String): ApplicantBundle {
        val trimmed = text.trim()
        require(trimmed.length <= MAX_TEXT_LENGTH) { "Join code is too large." }
        require(trimmed.startsWith(PREFIX)) { "Unsupported join code format." }
        val body = trimmed.substring(PREFIX.length)
        val parts = body.split(SEPARATOR)
        require(parts.size == 2) { "Join code does not hold exactly two artifacts." }
        val requestText = parts[0].trim()
        val claimText = parts[1].trim()
        require(requestText.startsWith(REQUEST_PREFIX) && claimText.startsWith(CLAIM_PREFIX)) {
            "Join code halves are in the wrong order or the wrong format."
        }
        // Decoding both is the validation: an artifact that its own codec
        // refuses never reaches the acceptance services.
        EnrollmentProofTextCodec.decode(requestText)
        SignedInvitationClaimTextCodec.decode(claimText)
        return ApplicantBundle(requestText, claimText)
    }
}
