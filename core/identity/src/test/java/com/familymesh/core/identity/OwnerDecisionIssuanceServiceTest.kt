package com.familymesh.core.identity

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.InitialOwnerTrust
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.OwnerDecisionRecordResult
import com.familymesh.core.common.domain.OwnerIssuedDecision
import com.familymesh.core.common.domain.PendingEnrollmentRequest
import com.familymesh.core.common.domain.TrustedInitialOwner
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerDecisionIssuanceServiceTest {

    private val ownerKeyPair = generateP256KeyPair()
    private val otherKeyPair = generateP256KeyPair()
    private val ownerKeyId = DeviceKeyFingerprint.fromEncodedPublicKey(ownerKeyPair.public.encoded)

    @Test
    fun issuesAndRecordsTheExactSignedDecision() = runBlocking {
        val ledger = FakeLedger()
        val service = service(ledger = ledger)

        val result = service.issue(
            request(),
            EnrollmentDecisionOutcome.APPROVED,
            decidedAtEpochMillis = 500L,
        )

        assertTrue(result.toString(), result is OwnerDecisionIssuanceResult.Issued)
        val issued = result as OwnerDecisionIssuanceResult.Issued
        assertTrue(issued.approved)
        assertEquals(1, ledger.records.size)
        assertEquals(issued.decisionText, ledger.records.single().decisionText)
        assertEquals("APPROVED", ledger.records.single().outcome)
        assertEquals(ownerKeyId, ledger.records.single().ownerDeviceKeyId)

        val decoded = EnrollmentDecisionTextCodec.decode(issued.decisionText)
        assertTrue(EnrollmentDecisionVerifier.verify(decoded, request(), pinnedOwner(), 500L))
    }

    @Test
    fun aSecondIssueReturnsTheRecordedArtifactInsteadOfSigningAgain() = runBlocking {
        val ledger = FakeLedger()
        val service = service(ledger = ledger)
        val first = service.issue(
            request(),
            EnrollmentDecisionOutcome.APPROVED,
            decidedAtEpochMillis = 500L,
        ) as OwnerDecisionIssuanceResult.Issued

        val second = service.issue(
            request(),
            EnrollmentDecisionOutcome.REJECTED,
            decidedAtEpochMillis = 600L,
        )

        assertTrue(second.toString(), second is OwnerDecisionIssuanceResult.AlreadyIssued)
        val alreadyIssued = second as OwnerDecisionIssuanceResult.AlreadyIssued
        assertTrue(alreadyIssued.approved)
        assertEquals(first.decisionText, alreadyIssued.decisionText)
        assertEquals(1, ledger.records.size)
    }

    @Test
    fun aDeviceThatIsNotTheOwnerIssuesNothing() = runBlocking {
        val ledger = FakeLedger()
        val service = service(ledger = ledger, signingKeyPair = otherKeyPair)

        assertEquals(
            OwnerDecisionIssuanceResult.NoLocalOwner,
            service.issue(
                request(),
                EnrollmentDecisionOutcome.APPROVED,
                decidedAtEpochMillis = 500L,
            ),
        )
        assertTrue(ledger.records.isEmpty())
    }

    @Test
    fun aRequestOutsideItsWindowIssuesNothing() = runBlocking {
        val ledger = FakeLedger()
        val service = service(ledger = ledger)

        assertEquals(
            OwnerDecisionIssuanceResult.RequestNotDecidable,
            service.issue(
                request(),
                EnrollmentDecisionOutcome.APPROVED,
                decidedAtEpochMillis = 1_000L,
            ),
        )
        assertTrue(ledger.records.isEmpty())
    }

    @Test
    fun aBlankDecisionTimeIsRefused() = runBlocking {
        val ledger = FakeLedger()
        val service = service(ledger = ledger)

        assertEquals(
            OwnerDecisionIssuanceResult.InvalidRequest,
            service.issue(
                request(),
                EnrollmentDecisionOutcome.APPROVED,
                decidedAtEpochMillis = -1L,
            ),
        )
        assertTrue(ledger.records.isEmpty())
    }

    @Test
    fun aStorageFailureIsNeverReportedAsIssued() = runBlocking {
        val ledger = FakeLedger(failOnRecord = true)
        val service = service(ledger = ledger)

        assertEquals(
            OwnerDecisionIssuanceResult.Unavailable,
            service.issue(
                request(),
                EnrollmentDecisionOutcome.APPROVED,
                decidedAtEpochMillis = 500L,
            ),
        )
        assertTrue(ledger.records.isEmpty())
    }

    private fun service(
        ledger: FakeLedger,
        signingKeyPair: KeyPair = ownerKeyPair,
    ): OwnerDecisionIssuanceService = OwnerDecisionIssuanceService(
        signer = EnrollmentDecisionSigner(
            trustRepository = object : InitialOwnerTrustRepository {
                override fun observeInitialOwners(): Flow<List<InitialOwnerTrust>> = flowOf(
                    listOf(
                        InitialOwnerTrust(
                            familySpaceId = "family-1",
                            ownerMemberId = "owner-1",
                            ownerDeviceKeyId = ownerKeyId,
                            establishedAtEpochMillis = 100L,
                        )
                    )
                )

                override suspend fun establishInitialOwner(
                    familySpaceId: String,
                    ownerDeviceKeyId: String,
                    displayName: String,
                    establishedAtEpochMillis: Long,
                ): Boolean = false
            },
            keyManager = FakeDeviceKeyManager(identity(signingKeyPair)),
            messageSigner = TestSigner(signingKeyPair.private),
        ),
        ledger = ledger,
    )

    private fun request() = PendingEnrollmentRequest(
        requestId = "request-1",
        familySpaceId = "family-1",
        deviceKeyId = "applicant-key",
        requestedRole = FamilyRole.MEMBER,
        createdAtEpochMillis = 200L,
        expiresAtEpochMillis = 1_000L,
        receivedAtEpochMillis = 250L,
    )

    private fun pinnedOwner() = TrustedInitialOwner(
        familySpaceId = "family-1",
        ownerMemberId = "owner-1",
        ownerDeviceKeyId = ownerKeyId,
        ownerPublicKeyBase64 = Base64.getEncoder().encodeToString(ownerKeyPair.public.encoded),
        establishedAtEpochMillis = 100L,
        pinnedAtEpochMillis = 150L,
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

    private class FakeDeviceKeyManager(
        private val identity: DevicePublicIdentity,
    ) : DeviceKeyManager {
        override suspend fun getPublicIdentity(): DevicePublicIdentity = identity

        override suspend fun createPublicIdentity(): DevicePublicIdentity = identity
    }

    private class FakeLedger(
        private val failOnRecord: Boolean = false,
    ) : OwnerDecisionLedgerRepository {
        val records = mutableListOf<OwnerIssuedDecision>()

        override suspend fun findIssuedDecision(
            familySpaceId: String,
            requestId: String,
        ): OwnerIssuedDecision? = records.firstOrNull {
            it.familySpaceId == familySpaceId && it.requestId == requestId
        }

        override fun observeIssuedDecisions(): Flow<List<OwnerIssuedDecision>> =
            flowOf(records.toList())

        override suspend fun recordIssuedDecision(
            decision: OwnerIssuedDecision,
        ): OwnerDecisionRecordResult {
            if (failOnRecord) throw IllegalStateException("ledger unavailable")
            val existing = findIssuedDecision(decision.familySpaceId, decision.requestId)
            if (existing != null) {
                return if (existing.outcome == decision.outcome &&
                    existing.decisionText == decision.decisionText
                ) {
                    OwnerDecisionRecordResult.ALREADY_RECORDED
                } else {
                    OwnerDecisionRecordResult.CONFLICT
                }
            }
            records += decision
            return OwnerDecisionRecordResult.RECORDED
        }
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
