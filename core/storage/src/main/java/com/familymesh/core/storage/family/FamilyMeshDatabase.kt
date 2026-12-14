package com.familymesh.core.storage.family

import android.content.Context
import com.familymesh.core.common.domain.invitation.InvitationException
import com.familymesh.core.common.domain.invitation.InvitationLifecyclePolicy
import com.familymesh.core.common.domain.invitation.InvitationState
import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "family_spaces")
data class FamilySpaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "family_members",
    foreignKeys = [
        ForeignKey(
            entity = FamilySpaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["familySpaceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["familySpaceId"])]
)
data class FamilyMemberEntity(
    @PrimaryKey val id: String,
    val familySpaceId: String,
    val displayName: String,
    val role: String,
    val joinedAtEpochMillis: Long
)

@Entity(tableName = "consumed_enrollment_nonces")
data class ConsumedEnrollmentNonceEntity(
    @PrimaryKey val nonceDigest: String,
    val familySpaceId: String,
    val requestId: String,
    val consumedAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
)

@Entity(
    tableName = "pending_enrollment_requests",
    primaryKeys = ["familySpaceId", "requestId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["receivedAtEpochMillis"]), Index(value = ["deviceKeyId"])]
)
data class PendingEnrollmentRequestEntity(
    val requestId: String,
    val familySpaceId: String,
    val deviceKeyId: String,
    val requestedRole: String,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val receivedAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "''")
    val displayName: String = "",
    @ColumnInfo(defaultValue = "''")
    val invitationId: String = "",
)

@Entity(
    tableName = "enrollment_decisions",
    primaryKeys = ["familySpaceId", "requestId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["ownerDeviceKeyId"]), Index(value = ["recordedAtEpochMillis"])]
)
data class EnrollmentDecisionEntity(
    val familySpaceId: String,
    val requestId: String,
    val applicantDeviceKeyId: String,
    val ownerDeviceKeyId: String,
    val outcome: String,
    val decidedAtEpochMillis: Long,
    val signatureBase64: String,
    val recordedAtEpochMillis: Long,
)

@Entity(
    tableName = "authenticated_family_devices",
    primaryKeys = ["familySpaceId", "requestId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["familySpaceId", "deviceKeyId"], unique = true)]
)
data class AuthenticatedFamilyDeviceEntity(
    val familySpaceId: String,
    val requestId: String,
    val deviceKeyId: String,
    val publicKeyBase64: String,
    val role: String,
    val joinedAtEpochMillis: Long,
    val acceptanceSignatureBase64: String,
    @ColumnInfo(defaultValue = "''")
    val displayName: String = "",
)

@Entity(
    tableName = "conversations",
    primaryKeys = ["familySpaceId", "peerDeviceKeyId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["conversationId"], unique = true)]
)
data class ConversationEntity(
    val conversationId: String,
    val familySpaceId: String,
    val peerDeviceKeyId: String,
    val createdAtEpochMillis: Long,
)

@Entity(
    tableName = "chat_messages",
    primaryKeys = ["id"],
    foreignKeys = [ForeignKey(entity = ConversationEntity::class, parentColumns = ["conversationId"], childColumns = ["conversationId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["conversationId", "sentAtEpochMillis"]),
        Index(value = ["senderDeviceKeyId"]),
    ]
)
data class ChatMessageEntity(
    val id: String,
    val conversationId: String,
    val familySpaceId: String,
    val senderDeviceKeyId: String,
    val recipientDeviceKeyId: String,
    val body: String,
    val sentAtEpochMillis: Long,
    val deliveryState: String,
    val outgoing: Boolean,
    // Rows written before v15 have no attachment metadata; null is "not one".
    val attachmentKind: String? = null,
    val fileName: String? = null,
    val attachmentByteCount: Long? = null,
    // Rows written before v17 were never opened on this device, so 0 is unread.
    @ColumnInfo(defaultValue = "0")
    val readLocallyAtEpochMillis: Long = 0,
)

@Entity(
    tableName = "peer_agreement_keys",
    primaryKeys = ["familySpaceId", "deviceKeyId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["agreementKeyId"])]
)
data class PeerAgreementKeyEntity(
    val familySpaceId: String,
    val deviceKeyId: String,
    val agreementKeyId: String,
    val publicKeyBase64: String,
    val verifiedAtEpochMillis: Long,
)

@Entity(
    tableName = "family_invitations",
    primaryKeys = ["id"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["familySpaceId", "createdAtEpochMillis"])]
)
data class FamilyInvitationEntity(
    val id: String,
    val familySpaceId: String,
    val role: String,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val state: String,
    val redeemedByDeviceKeyId: String?,
    val redeemedAtEpochMillis: Long?,
)

/**
 * One invitation this installation received and confirmed out of band.
 *
 * There is deliberately no foreign key to `family_spaces`: the invitee is not
 * a member of that family yet, so this record must survive even though the
 * family has no local row.
 */
@Entity(
    tableName = "received_invitations",
    primaryKeys = ["familySpaceId", "invitationId"],
    indices = [Index(value = ["inviterDeviceKeyId"])]
)
data class ReceivedInvitationEntity(
    val familySpaceId: String,
    val invitationId: String,
    val role: String,
    val expiresAtEpochMillis: Long,
    val inviterDeviceKeyId: String,
    val inviterKeyFingerprint: String,
    val confirmedAtEpochMillis: Long,
    val invitationText: String?,
)

@Entity(
    tableName = "conversation_chains",
    primaryKeys = ["familySpaceId", "peerDeviceKeyId", "direction"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["familySpaceId"])]
)
data class ConversationChainEntity(
    val familySpaceId: String,
    val peerDeviceKeyId: String,
    val direction: String,
    val chainKeyBase64: String,
    val nextCounter: Int,
)

@Dao
interface ReceivedInvitationDao {
    @Query("SELECT * FROM received_invitations ORDER BY confirmedAtEpochMillis DESC, invitationId ASC")
    fun observeReceivedInvitations(): Flow<List<ReceivedInvitationEntity>>

    @Query("SELECT * FROM received_invitations WHERE familySpaceId = :familySpaceId AND invitationId = :invitationId LIMIT 1")
    suspend fun getReceivedInvitation(
        familySpaceId: String,
        invitationId: String,
    ): ReceivedInvitationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReceivedInvitation(entity: ReceivedInvitationEntity): Long

    @Query("DELETE FROM received_invitations WHERE familySpaceId = :familySpaceId AND invitationId = :invitationId")
    suspend fun deleteReceivedInvitation(familySpaceId: String, invitationId: String): Int
}

@Dao
interface ConversationChainDao {
    @Query(
        "SELECT * FROM conversation_chains " +
            "WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId " +
            "AND direction = :direction LIMIT 1"
    )
    suspend fun getChain(
        familySpaceId: String,
        peerDeviceKeyId: String,
        direction: String,
    ): ConversationChainEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChain(entity: ConversationChainEntity): Long

    @Query(
        "UPDATE conversation_chains SET chainKeyBase64 = :chainKeyBase64, nextCounter = :nextCounter " +
            "WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId " +
            "AND direction = :direction"
    )
    suspend fun updateChain(
        familySpaceId: String,
        peerDeviceKeyId: String,
        direction: String,
        chainKeyBase64: String,
        nextCounter: Int,
    ): Int

    @Query("DELETE FROM conversation_chains WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId")
    suspend fun deleteChains(familySpaceId: String, peerDeviceKeyId: String): Int

    @Query("DELETE FROM conversation_chains WHERE familySpaceId = :familySpaceId")
    suspend fun deleteChainsForFamily(familySpaceId: String): Int
}

@Dao
interface EnrollmentNonceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNonce(entity: ConsumedEnrollmentNonceEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPendingRequest(entity: PendingEnrollmentRequestEntity)

    @Query("SELECT * FROM pending_enrollment_requests ORDER BY receivedAtEpochMillis DESC, requestId ASC")
    fun observePendingRequests(): Flow<List<PendingEnrollmentRequestEntity>>

    @Query("SELECT * FROM pending_enrollment_requests WHERE familySpaceId = :familySpaceId AND requestId = :requestId LIMIT 1")
    suspend fun getPendingRequest(familySpaceId: String, requestId: String): PendingEnrollmentRequestEntity?

    @Query("DELETE FROM pending_enrollment_requests WHERE familySpaceId = :familySpaceId AND requestId = :requestId")
    suspend fun deletePendingRequest(familySpaceId: String, requestId: String): Int

    /**
     * Binds the invitation a verified claim named (ADR 0037) and only when the
     * request is still pending and unbound, so the first binding wins.
     */
    @Query(
        "UPDATE pending_enrollment_requests SET invitationId = :invitationId " +
            "WHERE familySpaceId = :familySpaceId AND requestId = :requestId AND invitationId = ''"
    )
    suspend fun bindPendingRequestInvitation(
        familySpaceId: String,
        requestId: String,
        invitationId: String,
    ): Int

    @Query("SELECT * FROM authenticated_family_devices WHERE familySpaceId = :familySpaceId AND requestId = :requestId LIMIT 1")
    suspend fun getAuthenticatedDevice(familySpaceId: String, requestId: String): AuthenticatedFamilyDeviceEntity?

    @Query(
        "SELECT * FROM authenticated_family_devices " +
            "WHERE familySpaceId = :familySpaceId AND deviceKeyId = :deviceKeyId LIMIT 1"
    )
    suspend fun getAuthenticatedDeviceByDeviceKeyId(
        familySpaceId: String,
        deviceKeyId: String,
    ): AuthenticatedFamilyDeviceEntity?

    @Query("SELECT * FROM authenticated_family_devices WHERE familySpaceId = :familySpaceId ORDER BY joinedAtEpochMillis ASC, requestId ASC")
    fun observeAuthenticatedDevices(familySpaceId: String): Flow<List<AuthenticatedFamilyDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAuthenticatedDevice(entity: AuthenticatedFamilyDeviceEntity): Long

    @Query(
        "DELETE FROM authenticated_family_devices " +
            "WHERE familySpaceId = :familySpaceId AND deviceKeyId = :deviceKeyId"
    )
    suspend fun deleteAuthenticatedDevice(familySpaceId: String, deviceKeyId: String): Int

    @Transaction
    suspend fun finalizeAuthenticatedDevice(device: AuthenticatedFamilyDeviceEntity): String {
        val existing = getAuthenticatedDevice(device.familySpaceId, device.requestId)
        if (existing != null) return if (existing == device) "ALREADY_FINALIZED" else "CONFLICT"
        val pending = getPendingRequest(device.familySpaceId, device.requestId)
            ?: return "REQUEST_NOT_PENDING"
        if (pending.deviceKeyId != device.deviceKeyId ||
            pending.requestedRole != device.role ||
            device.joinedAtEpochMillis < pending.createdAtEpochMillis ||
            device.joinedAtEpochMillis >= pending.expiresAtEpochMillis
        ) return "CONFLICT"
        if (insertAuthenticatedDevice(device) == -1L) return "CONFLICT"
        if (deletePendingRequest(device.familySpaceId, device.requestId) != 1) {
            throw IllegalStateException("Pending request changed during finalization.")
        }
        return "FINALIZED"
    }

    @Query("SELECT * FROM enrollment_decisions ORDER BY recordedAtEpochMillis DESC, requestId ASC")
    fun observeDecisions(): Flow<List<EnrollmentDecisionEntity>>

    @Query("SELECT * FROM enrollment_decisions WHERE familySpaceId = :familySpaceId AND requestId = :requestId LIMIT 1")
    suspend fun getDecision(familySpaceId: String, requestId: String): EnrollmentDecisionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDecision(entity: EnrollmentDecisionEntity): Long

    @Transaction
    suspend fun persistDecision(
        decision: EnrollmentDecisionEntity,
        nowEpochMillis: Long,
    ): String {
        val existing = getDecision(decision.familySpaceId, decision.requestId)
        if (existing != null) {
            return if (existing == decision) "ALREADY_RECORDED" else "CONFLICT"
        }
        val pending = getPendingRequest(decision.familySpaceId, decision.requestId)
            ?: return "REQUEST_NOT_PENDING"
        if (pending.deviceKeyId != decision.applicantDeviceKeyId ||
            decision.decidedAtEpochMillis < pending.createdAtEpochMillis ||
            decision.decidedAtEpochMillis >= pending.expiresAtEpochMillis ||
            decision.recordedAtEpochMillis != nowEpochMillis
        ) return "CONFLICT"
        if (insertDecision(decision) == -1L) return "CONFLICT"
        if (deletePendingRequest(decision.familySpaceId, decision.requestId) != 1) {
            throw IllegalStateException("Pending request changed during decision transaction.")
        }
        return "RECORDED"
    }

    @Query("DELETE FROM consumed_enrollment_nonces WHERE expiresAtEpochMillis <= :nowEpochMillis")
    suspend fun deleteExpiredNonces(nowEpochMillis: Long)

    @Transaction
    suspend fun consumeNonce(
        nonce: ConsumedEnrollmentNonceEntity,
        pending: PendingEnrollmentRequestEntity,
        nowEpochMillis: Long,
    ): Boolean {
        deleteExpiredNonces(nowEpochMillis)
        if (insertNonce(nonce) == -1L) return false
        insertPendingRequest(pending)
        return true
    }
}

/** One chat-list row: a conversation with its latest message and queued count. */
data class ChatSummaryEntity(
    val conversationId: String,
    val peerDeviceKeyId: String,
    val lastBody: String?,
    val lastSentAtEpochMillis: Long?,
    val lastOutgoing: Int?,
    val lastDeliveryState: String?,
    val queuedCount: Int,
    val unreadCount: Int,
)

@Dao
interface MessagingDao {
    @Query("SELECT * FROM conversations WHERE familySpaceId = :familySpaceId ORDER BY createdAtEpochMillis DESC, conversationId ASC")
    fun observeConversations(familySpaceId: String): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT c.conversationId AS conversationId,
               c.peerDeviceKeyId AS peerDeviceKeyId,
               m.body AS lastBody,
               m.sentAtEpochMillis AS lastSentAtEpochMillis,
               m.outgoing AS lastOutgoing,
               m.deliveryState AS lastDeliveryState,
               (SELECT COUNT(*) FROM chat_messages q
                 WHERE q.conversationId = c.conversationId
                   AND q.outgoing = 1 AND q.deliveryState = 'QUEUED') AS queuedCount,
               (SELECT COUNT(*) FROM chat_messages u
                 WHERE u.conversationId = c.conversationId
                   AND u.outgoing = 0 AND u.readLocallyAtEpochMillis = 0) AS unreadCount
        FROM conversations c
        LEFT JOIN chat_messages m ON m.id = (
            SELECT m2.id FROM chat_messages m2
            WHERE m2.conversationId = c.conversationId
            ORDER BY m2.sentAtEpochMillis DESC, m2.id DESC LIMIT 1
        )
        WHERE c.familySpaceId = :familySpaceId
        ORDER BY m.sentAtEpochMillis IS NULL, m.sentAtEpochMillis DESC
        """
    )
    fun observeChats(familySpaceId: String): Flow<List<ChatSummaryEntity>>

    @Query("SELECT * FROM conversations ORDER BY createdAtEpochMillis DESC, conversationId ASC")
    suspend fun listConversations(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId LIMIT 1")
    suspend fun getConversation(familySpaceId: String, peerDeviceKeyId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertConversation(entity: ConversationEntity): Long

    @Query("DELETE FROM conversations WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId")
    suspend fun deleteConversation(familySpaceId: String, peerDeviceKeyId: String): Int

    @Transaction
    suspend fun ensureConversation(entity: ConversationEntity): ConversationEntity {
        getConversation(entity.familySpaceId, entity.peerDeviceKeyId)?.let { return it }
        insertConversation(entity)
        return getConversation(entity.familySpaceId, entity.peerDeviceKeyId)
            ?: throw IllegalStateException("Conversation was not persisted.")
    }

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY sentAtEpochMillis ASC, id ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
    suspend fun getMessage(id: String): ChatMessageEntity?

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: String): Int

    @Query(
        "SELECT * FROM chat_messages " +
            "WHERE conversationId = :conversationId AND deliveryState = 'QUEUED' AND outgoing = 1 " +
            "ORDER BY sentAtEpochMillis ASC, id ASC"
    )
    suspend fun getQueuedMessages(conversationId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(entity: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET deliveryState = :deliveryState WHERE id = :id")
    suspend fun updateDeliveryState(id: String, deliveryState: String): Int

    @Query(
        "UPDATE chat_messages SET readLocallyAtEpochMillis = :readAtEpochMillis " +
            "WHERE readLocallyAtEpochMillis = 0 AND outgoing = 0 AND conversationId IN " +
            "(SELECT conversationId FROM conversations " +
            "WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId)"
    )
    suspend fun markIncomingReadUpTo(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int

    @Query(
        "UPDATE chat_messages SET deliveryState = 'READ' " +
            "WHERE outgoing = 1 AND deliveryState IN ('SENT', 'DELIVERED') " +
            "AND sentAtEpochMillis <= :readAtEpochMillis AND conversationId IN " +
            "(SELECT conversationId FROM conversations " +
            "WHERE familySpaceId = :familySpaceId AND peerDeviceKeyId = :peerDeviceKeyId)"
    )
    suspend fun markOutgoingReadUpTo(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int

    @Query("SELECT * FROM peer_agreement_keys WHERE familySpaceId = :familySpaceId AND deviceKeyId = :deviceKeyId LIMIT 1")
    suspend fun getPeerAgreementKey(familySpaceId: String, deviceKeyId: String): PeerAgreementKeyEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPeerAgreementKey(entity: PeerAgreementKeyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replacePeerAgreementKey(entity: PeerAgreementKeyEntity): Long

    @Query("DELETE FROM peer_agreement_keys WHERE familySpaceId = :familySpaceId AND deviceKeyId = :deviceKeyId")
    suspend fun deletePeerAgreementKey(familySpaceId: String, deviceKeyId: String): Int
}

@Dao
interface InvitationDao {
    @Query("SELECT * FROM family_invitations WHERE familySpaceId = :familySpaceId ORDER BY createdAtEpochMillis DESC, id ASC")
    fun observeInvitations(familySpaceId: String): Flow<List<FamilyInvitationEntity>>

    @Query("SELECT * FROM family_invitations WHERE id = :id LIMIT 1")
    suspend fun getInvitation(id: String): FamilyInvitationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvitation(entity: FamilyInvitationEntity)

    @Query(
        "UPDATE family_invitations SET state = :state, redeemedByDeviceKeyId = :deviceKeyId, " +
            "redeemedAtEpochMillis = :nowEpochMillis WHERE id = :id AND state = 'PENDING'"
    )
    suspend fun markRedeemed(
        id: String,
        state: String,
        deviceKeyId: String,
        nowEpochMillis: Long,
    ): Int

    @Query("UPDATE family_invitations SET state = :state WHERE id = :id AND state = 'PENDING'")
    suspend fun markState(id: String, state: String): Int

    @Transaction
    suspend fun redeemInvitation(id: String, deviceKeyId: String, nowEpochMillis: Long): String {
        val invitation = getInvitation(id)?.toDomain() ?: return "NOT_FOUND"
        val redeemed = try {
            InvitationLifecyclePolicy.redeem(invitation, deviceKeyId, nowEpochMillis)
        } catch (failure: InvitationException) {
            return when (failure) {
                is InvitationException.AlreadyRedeemed -> "ALREADY_REDEEMED"
                is InvitationException.Revoked -> "REVOKED"
                is InvitationException.NotRevocable -> "CONFLICT"
                else -> "EXPIRED"
            }
        }
        if (markRedeemed(
                id = redeemed.id,
                state = redeemed.state.name,
                deviceKeyId = deviceKeyId,
                nowEpochMillis = nowEpochMillis,
            ) != 1
        ) {
            return "CONFLICT"
        }
        return "REDEEMED"
    }

    @Transaction
    suspend fun revokeInvitation(id: String, nowEpochMillis: Long): Boolean {
        val invitation = getInvitation(id)?.toDomain() ?: return false
        return try {
            InvitationLifecyclePolicy.revoke(invitation, nowEpochMillis)
            markState(id, InvitationState.REVOKED.name) == 1
        } catch (_: InvitationException) {
            false
        }
    }
}

@Entity(
    tableName = "initial_owner_trust",
    primaryKeys = ["familySpaceId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["ownerDeviceKeyId"])]
)
data class InitialOwnerTrustEntity(
    val familySpaceId: String,
    val ownerMemberId: String,
    val ownerDeviceKeyId: String,
    val establishedAtEpochMillis: Long,
)

@Entity(tableName = "trusted_initial_owners", primaryKeys = ["familySpaceId"], indices = [Index(value = ["ownerDeviceKeyId"])])
data class TrustedInitialOwnerEntity(
    val familySpaceId: String,
    val ownerMemberId: String,
    val ownerDeviceKeyId: String,
    val ownerPublicKeyBase64: String,
    val establishedAtEpochMillis: Long,
    val pinnedAtEpochMillis: Long,
)

/**
 * The owner's own ledger of the exact decisions this installation signed.
 *
 * It is separate from `enrollment_decisions`, which is the applicant-side
 * table: one record is what this device said as the family owner, the other is
 * what it accepted as an applicant (ADR 0008).
 */
@Entity(
    tableName = "owner_issued_decisions",
    primaryKeys = ["familySpaceId", "requestId"],
    foreignKeys = [ForeignKey(entity = FamilySpaceEntity::class, parentColumns = ["id"], childColumns = ["familySpaceId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["familySpaceId", "recordedAtEpochMillis"]),
        Index(value = ["ownerDeviceKeyId"]),
    ]
)
data class OwnerIssuedDecisionEntity(
    val familySpaceId: String,
    val requestId: String,
    val applicantDeviceKeyId: String,
    val ownerDeviceKeyId: String,
    val outcome: String,
    val decidedAtEpochMillis: Long,
    val decisionText: String,
    val recordedAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "''")
    val invitationId: String = "",
)

@Dao
interface OwnerDecisionDao {
    @Query(
        "SELECT * FROM owner_issued_decisions " +
            "WHERE familySpaceId = :familySpaceId AND requestId = :requestId LIMIT 1"
    )
    suspend fun getIssuedDecision(
        familySpaceId: String,
        requestId: String,
    ): OwnerIssuedDecisionEntity?

    @Query(
        "SELECT * FROM owner_issued_decisions " +
            "ORDER BY recordedAtEpochMillis DESC, requestId ASC"
    )
    fun observeIssuedDecisions(): Flow<List<OwnerIssuedDecisionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIssuedDecision(entity: OwnerIssuedDecisionEntity): Long

    /**
     * Records the first artifact for one request and never overwrites it.
     *
     * The recording time is local, so a repeat of the same signed artifact is
     * idempotent even when it is recorded again later.
     */
    @Transaction
    suspend fun recordIssuedDecision(entity: OwnerIssuedDecisionEntity): String {
        val existing = getIssuedDecision(entity.familySpaceId, entity.requestId)
        if (existing != null) {
            return if (existing.outcome == entity.outcome &&
                existing.applicantDeviceKeyId == entity.applicantDeviceKeyId &&
                existing.ownerDeviceKeyId == entity.ownerDeviceKeyId &&
                existing.decidedAtEpochMillis == entity.decidedAtEpochMillis &&
                existing.decisionText == entity.decisionText &&
                existing.invitationId == entity.invitationId
            ) {
                "ALREADY_RECORDED"
            } else {
                "CONFLICT"
            }
        }
        return if (insertIssuedDecision(entity) != -1L) "RECORDED" else "CONFLICT"
    }
}

@Dao
interface FamilySpaceDao {
    @Query("SELECT * FROM family_spaces ORDER BY createdAtEpochMillis DESC, id ASC")
    fun observeFamilySpaces(): Flow<List<FamilySpaceEntity>>

    @Query(
        "SELECT * FROM family_members " +
            "WHERE familySpaceId = :familySpaceId " +
            "ORDER BY joinedAtEpochMillis ASC, id ASC"
    )
    fun observeMembers(familySpaceId: String): Flow<List<FamilyMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFamilySpace(entity: FamilySpaceEntity)

    @Query("UPDATE family_spaces SET name = :name WHERE id = :familySpaceId")
    suspend fun renameFamilySpace(familySpaceId: String, name: String): Int

    @Query("DELETE FROM family_spaces WHERE id = :familySpaceId")
    suspend fun deleteFamilySpace(familySpaceId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFamilyMember(entity: FamilyMemberEntity)

    @Query("SELECT * FROM initial_owner_trust ORDER BY establishedAtEpochMillis ASC, familySpaceId ASC")
    fun observeInitialOwners(): Flow<List<InitialOwnerTrustEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialOwnerTrust(entity: InitialOwnerTrustEntity): Long

    @Transaction
    suspend fun establishInitialOwner(trust: InitialOwnerTrustEntity, owner: FamilyMemberEntity): Boolean {
        if (insertInitialOwnerTrust(trust) == -1L) return false
        insertFamilyMember(owner)
        return true
    }

    @Query("SELECT * FROM trusted_initial_owners ORDER BY pinnedAtEpochMillis ASC, familySpaceId ASC")
    fun observeTrustedOwners(): Flow<List<TrustedInitialOwnerEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrustedOwner(entity: TrustedInitialOwnerEntity): Long

    @Query("SELECT * FROM trusted_initial_owners WHERE familySpaceId = :familySpaceId LIMIT 1")
    suspend fun getTrustedOwner(familySpaceId: String): TrustedInitialOwnerEntity?

    @Query("DELETE FROM trusted_initial_owners WHERE familySpaceId = :familySpaceId")
    suspend fun deleteTrustedOwner(familySpaceId: String): Int
}

@Database(
    entities = [FamilySpaceEntity::class, FamilyMemberEntity::class, ConsumedEnrollmentNonceEntity::class, PendingEnrollmentRequestEntity::class, InitialOwnerTrustEntity::class, TrustedInitialOwnerEntity::class, EnrollmentDecisionEntity::class, AuthenticatedFamilyDeviceEntity::class, ConversationEntity::class, ChatMessageEntity::class, PeerAgreementKeyEntity::class, FamilyInvitationEntity::class, ReceivedInvitationEntity::class, ConversationChainEntity::class, OwnerIssuedDecisionEntity::class],
    version = 17,
    exportSchema = true
)
abstract class FamilyMeshDatabase : RoomDatabase() {
    abstract fun familySpaceDao(): FamilySpaceDao
    abstract fun enrollmentNonceDao(): EnrollmentNonceDao
    abstract fun messagingDao(): MessagingDao
    abstract fun invitationDao(): InvitationDao
    abstract fun receivedInvitationDao(): ReceivedInvitationDao
    abstract fun conversationChainDao(): ConversationChainDao
    abstract fun ownerDecisionDao(): OwnerDecisionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS consumed_enrollment_nonces (" +
                        "nonceDigest TEXT NOT NULL PRIMARY KEY, " +
                        "familySpaceId TEXT NOT NULL, " +
                        "requestId TEXT NOT NULL, " +
                        "consumedAtEpochMillis INTEGER NOT NULL, " +
                        "expiresAtEpochMillis INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS pending_enrollment_requests (" +
                        "requestId TEXT NOT NULL, familySpaceId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, " +
                        "requestedRole TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, " +
                        "expiresAtEpochMillis INTEGER NOT NULL, receivedAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, requestId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_enrollment_requests_receivedAtEpochMillis ON pending_enrollment_requests(receivedAtEpochMillis)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_enrollment_requests_deviceKeyId ON pending_enrollment_requests(deviceKeyId)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS initial_owner_trust (" +
                        "familySpaceId TEXT NOT NULL PRIMARY KEY, ownerMemberId TEXT NOT NULL, " +
                        "ownerDeviceKeyId TEXT NOT NULL, establishedAtEpochMillis INTEGER NOT NULL, " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_initial_owner_trust_ownerDeviceKeyId ON initial_owner_trust(ownerDeviceKeyId)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS enrollment_decisions (" +
                        "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, applicantDeviceKeyId TEXT NOT NULL, " +
                        "ownerDeviceKeyId TEXT NOT NULL, outcome TEXT NOT NULL, decidedAtEpochMillis INTEGER NOT NULL, " +
                        "signatureBase64 TEXT NOT NULL, recordedAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, requestId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_enrollment_decisions_ownerDeviceKeyId ON enrollment_decisions(ownerDeviceKeyId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_enrollment_decisions_recordedAtEpochMillis ON enrollment_decisions(recordedAtEpochMillis)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS trusted_initial_owners (familySpaceId TEXT NOT NULL PRIMARY KEY, ownerMemberId TEXT NOT NULL, ownerDeviceKeyId TEXT NOT NULL, ownerPublicKeyBase64 TEXT NOT NULL, establishedAtEpochMillis INTEGER NOT NULL, pinnedAtEpochMillis INTEGER NOT NULL)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_trusted_initial_owners_ownerDeviceKeyId ON trusted_initial_owners(ownerDeviceKeyId)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS authenticated_family_devices (" +
                        "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, " +
                        "publicKeyBase64 TEXT NOT NULL, role TEXT NOT NULL, joinedAtEpochMillis INTEGER NOT NULL, " +
                        "acceptanceSignatureBase64 TEXT NOT NULL, PRIMARY KEY(familySpaceId, requestId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_authenticated_family_devices_familySpaceId_deviceKeyId ON authenticated_family_devices(familySpaceId, deviceKeyId)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS conversations (" +
                        "conversationId TEXT NOT NULL, familySpaceId TEXT NOT NULL, " +
                        "peerDeviceKeyId TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, peerDeviceKeyId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_conversations_conversationId " +
                        "ON conversations(conversationId)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS chat_messages (" +
                        "id TEXT NOT NULL, conversationId TEXT NOT NULL, familySpaceId TEXT NOT NULL, " +
                        "senderDeviceKeyId TEXT NOT NULL, recipientDeviceKeyId TEXT NOT NULL, " +
                        "body TEXT NOT NULL, sentAtEpochMillis INTEGER NOT NULL, " +
                        "deliveryState TEXT NOT NULL, outgoing INTEGER NOT NULL, " +
                        "PRIMARY KEY(id), " +
                        "FOREIGN KEY(conversationId) REFERENCES conversations(conversationId) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_chat_messages_conversationId_sentAtEpochMillis " +
                        "ON chat_messages(conversationId, sentAtEpochMillis)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_chat_messages_senderDeviceKeyId " +
                        "ON chat_messages(senderDeviceKeyId)"
                )
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS peer_agreement_keys (" +
                        "familySpaceId TEXT NOT NULL, deviceKeyId TEXT NOT NULL, " +
                        "agreementKeyId TEXT NOT NULL, publicKeyBase64 TEXT NOT NULL, " +
                        "verifiedAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, deviceKeyId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_peer_agreement_keys_agreementKeyId " +
                        "ON peer_agreement_keys(agreementKeyId)"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS family_invitations (" +
                        "id TEXT NOT NULL, familySpaceId TEXT NOT NULL, role TEXT NOT NULL, " +
                        "createdAtEpochMillis INTEGER NOT NULL, expiresAtEpochMillis INTEGER NOT NULL, " +
                        "state TEXT NOT NULL, redeemedByDeviceKeyId TEXT, redeemedAtEpochMillis INTEGER, " +
                        "PRIMARY KEY(id), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_family_invitations_familySpaceId_createdAtEpochMillis " +
                        "ON family_invitations(familySpaceId, createdAtEpochMillis)"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS received_invitations (" +
                        "familySpaceId TEXT NOT NULL, invitationId TEXT NOT NULL, role TEXT NOT NULL, " +
                        "expiresAtEpochMillis INTEGER NOT NULL, inviterDeviceKeyId TEXT NOT NULL, " +
                        "inviterKeyFingerprint TEXT NOT NULL, confirmedAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, invitationId))"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_received_invitations_inviterDeviceKeyId " +
                        "ON received_invitations(inviterDeviceKeyId)"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS conversation_chains (" +
                        "familySpaceId TEXT NOT NULL, peerDeviceKeyId TEXT NOT NULL, " +
                        "direction TEXT NOT NULL, chainKeyBase64 TEXT NOT NULL, nextCounter INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, peerDeviceKeyId, direction), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_conversation_chains_familySpaceId " +
                        "ON conversation_chains(familySpaceId)"
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // The confirmed invitation text is nullable on purpose: rows written
                // before v12 have no text to re-present in an invitation claim.
                database.execSQL(
                    "ALTER TABLE received_invitations ADD COLUMN invitationText TEXT"
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS owner_issued_decisions (" +
                        "familySpaceId TEXT NOT NULL, requestId TEXT NOT NULL, " +
                        "applicantDeviceKeyId TEXT NOT NULL, ownerDeviceKeyId TEXT NOT NULL, " +
                        "outcome TEXT NOT NULL, decidedAtEpochMillis INTEGER NOT NULL, " +
                        "decisionText TEXT NOT NULL, recordedAtEpochMillis INTEGER NOT NULL, " +
                        "PRIMARY KEY(familySpaceId, requestId), " +
                        "FOREIGN KEY(familySpaceId) REFERENCES family_spaces(id) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "index_owner_issued_decisions_familySpaceId_recordedAtEpochMillis " +
                        "ON owner_issued_decisions(familySpaceId, recordedAtEpochMillis)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_owner_issued_decisions_ownerDeviceKeyId " +
                        "ON owner_issued_decisions(ownerDeviceKeyId)"
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // A name is absent on purpose for rows written before v14: the
                // enrollment request of that version carried none.
                database.execSQL(
                    "ALTER TABLE pending_enrollment_requests " +
                        "ADD COLUMN displayName TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE authenticated_family_devices " +
                        "ADD COLUMN displayName TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Attachment metadata is absent on purpose for rows written
                // before v15: those messages carry text only.
                database.execSQL(
                    "ALTER TABLE chat_messages ADD COLUMN attachmentKind TEXT"
                )
                database.execSQL(
                    "ALTER TABLE chat_messages ADD COLUMN fileName TEXT"
                )
                database.execSQL(
                    "ALTER TABLE chat_messages ADD COLUMN attachmentByteCount INTEGER"
                )
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // No invitation is bound on purpose for rows written before v16:
                // those requests and decisions were made without a claim
                // (ADR 0037).
                database.execSQL(
                    "ALTER TABLE pending_enrollment_requests " +
                        "ADD COLUMN invitationId TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE owner_issued_decisions " +
                        "ADD COLUMN invitationId TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Rows written before v17 were never opened on this device, so
                // 0 keeps them unread and the chat list counts them.
                database.execSQL(
                    "ALTER TABLE chat_messages " +
                        "ADD COLUMN readLocallyAtEpochMillis INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        internal fun migrationsForTesting(): Array<Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
            MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
            MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
            MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
        )

        fun create(context: Context): FamilyMeshDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                FamilyMeshDatabase::class.java,
                "familymesh.db"
            ).addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
                MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
                MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
            ).build()
    }
}
