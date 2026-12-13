package com.familymesh.core.messaging

import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.EnrollmentFinalizationResult
import com.familymesh.core.common.domain.FamilyAuthorizationResult
import com.familymesh.core.common.domain.FamilyAuthorizationService
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.PendingEnrollmentRequest
import com.familymesh.core.common.domain.ResolvedFamilyActor
import com.familymesh.core.common.domain.TrustedFamilyMembershipResolver
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.InvitationClaimSigner
import com.familymesh.core.crypto.SignedInvitationClaim
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitationClaimAcceptanceServiceTest {

    private val inviterKeyPair = generateP256KeyPair()
    private val applicantKeyPair = generateP256KeyPair()
    private val now = 2_000L

    @Test
    fun acceptsAClaimFromAnOwnerAndMatchingRequest() = runBlocking {
        val service = service(request = request(), inviterIsOwner = true)

        val result = service.verifyClaim(
            claim = claim(),
            nowEpochMillis = now,
        )

        assertTrue(result.toString(), result is InvitationClaimAcceptanceResult.Verified)
        assertEquals(
            "invitation-1",
            (result as InvitationClaimAcceptanceResult.Verified).claim.invitationId,
        )
    }

    @Test
    fun refusesAClaimWithoutAPendingRequest() = runBlocking {
        val service = service(request = null, inviterIsOwner = true)

        assertEquals(
            InvitationClaimAcceptanceResult.RequestNotFound,
            service.verifyClaim(claim(), now),
        )
    }

    @Test
    fun refusesAClaimFromAnInviterWithoutAuthority() = runBlocking {
        val service = service(request = request(), inviterIsOwner = false)

        assertEquals(
            InvitationClaimAcceptanceResult.InviterNotAuthorized,
            service.verifyClaim(claim(), now),
        )
    }

    @Test
    fun refusesAClaimWhoseRoleDoesNotMatchTheRequest() = runBlocking {
        val service = service(request = request(FamilyRole.ADMIN), inviterIsOwner = true)

        assertEquals(
            InvitationClaimAcceptanceResult.InvalidClaim,
            service.verifyClaim(claim(), now),
        )
    }

    @Test
    fun refusesAClaimPinnedToAnotherApplicantKey() = runBlocking {
        val service = service(request = request(), inviterIsOwner = true)

        assertEquals(
            InvitationClaimAcceptanceResult.InvalidClaim,
            service.verifyClaim(
                claim = claim(),
                nowEpochMillis = now,
                trustedApplicantSigningPublicKeyBytes = inviterKeyPair.public.encoded,
            ),
        )
    }

    private fun service(
        request: PendingEnrollmentRequest?,
        inviterIsOwner: Boolean,
    ): InvitationClaimAcceptanceService {
        val finalization = object : EnrollmentFinalizationRepository {
            override fun observeAuthenticatedDevices(
                familySpaceId: String,
            ): Flow<List<com.familymesh.core.common.domain.AuthenticatedFamilyDevice>> =
                flowOf(emptyList())

            override suspend fun findPendingRequest(
                familySpaceId: String,
                requestId: String,
            ): PendingEnrollmentRequest? = request

            override suspend fun recordVerifiedInvitation(
                familySpaceId: String,
                requestId: String,
                invitationId: String,
            ): Boolean = request != null

            override suspend fun findFinalized(
                familySpaceId: String,
                requestId: String,
                deviceKeyId: String,
                acceptanceSignatureBase64: String,
            ): EnrollmentFinalizationResult = EnrollmentFinalizationResult.REQUEST_NOT_PENDING

            override suspend fun finalizeEnrollment(
                device: com.familymesh.core.common.domain.AuthenticatedFamilyDevice,
            ): EnrollmentFinalizationResult = EnrollmentFinalizationResult.CONFLICT
        }
        val resolver = object : TrustedFamilyMembershipResolver {
            override suspend fun resolveActor(
                familySpaceId: String,
                actorDeviceKeyId: String,
            ): ResolvedFamilyActor? {
                if (!inviterIsOwner) return null
                if (actorDeviceKeyId != identity(inviterKeyPair).keyId) {
                    return ResolvedFamilyActor(
                        familySpaceId = familySpaceId,
                        memberId = "someone-else",
                        deviceKeyId = actorDeviceKeyId,
                        role = FamilyRole.MEMBER,
                        membershipVersion = 1L,
                    )
                }
                return ResolvedFamilyActor(
                    familySpaceId = familySpaceId,
                    memberId = "owner-member",
                    deviceKeyId = actorDeviceKeyId,
                    role = FamilyRole.OWNER,
                    membershipVersion = 1L,
                )
            }
        }
        return InvitationClaimAcceptanceService(
            finalization = finalization,
            authorizationService = FamilyAuthorizationService(resolver),
        )
    }

    private fun claim(): SignedInvitationClaim = runBlocking {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
        val signed = FamilyInvitationSigner(TestSigner(inviterKeyPair.private))
            .sign(invitation, identity(inviterKeyPair))
        InvitationClaimSigner(TestSigner(applicantKeyPair.private)).sign(
            familySpaceId = "family-1",
            requestId = "request-1",
            applicantIdentity = identity(applicantKeyPair),
            invitation = signed,
        )
    }

    private fun request(role: FamilyRole = FamilyRole.MEMBER) = PendingEnrollmentRequest(
        requestId = "request-1",
        familySpaceId = "family-1",
        deviceKeyId = identity(applicantKeyPair).keyId,
        requestedRole = role,
        createdAtEpochMillis = 1_500L,
        expiresAtEpochMillis = 61_000L,
        receivedAtEpochMillis = 1_600L,
    )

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
