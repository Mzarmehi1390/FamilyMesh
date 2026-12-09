package com.familymesh.core.common.domain.messaging

/**
 * Storage boundary for the verified P-256 ECDH agreement key of one peer
 * device.
 *
 * Only a key whose signed binding was verified against the peer's
 * authenticated-device record may be written here. A stored key is not proof
 * of current family membership; the caller must still resolve the peer from
 * trusted membership state.
 */
interface PeerAgreementKeyRepository {
    /**
     * Stores one verified agreement key.
     *
     * Returns false when a different key is already stored for the same
     * family/device pair; a silently replaced agreement key would allow a
     * downgrade.
     */
    suspend fun storeVerifiedAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
        agreementKeyId: String,
        agreementPublicKeyBytes: ByteArray,
        verifiedAtEpochMillis: Long,
    ): Boolean

    suspend fun findAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
    ): ByteArray?

    /** Drops the stored key for one peer; used when its device is removed. */
    suspend fun deleteAgreementKey(familySpaceId: String, deviceKeyId: String): Boolean
}
