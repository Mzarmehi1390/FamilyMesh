package com.familymesh.app.mesh

import android.content.Context
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.messaging.AgreementKeyAcceptanceService
import com.familymesh.core.messaging.ConversationRatchetService
import com.familymesh.core.messaging.MessageDeliveryService
import com.familymesh.core.messaging.MessageReceiveService
import com.familymesh.core.messaging.MessageReceiptService
import com.familymesh.core.messaging.MessageSendService
import com.familymesh.core.transport.BleMeshTransport
import com.familymesh.core.transport.MeshTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the one radio transport of this installation and the services that run
 * over it.
 *
 * The transport needs the local device key ID, which only exists after the
 * setup flow has provisioned the identity, so it is created on first start
 * rather than in the dependency graph.
 */
class MeshRuntime(
    private val context: Context,
    private val deviceKeyManager: DeviceKeyManager,
    private val cipherSuite: MessageCipherSuite,
    private val repository: MessagingRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val agreementKeyAcceptanceService: AgreementKeyAcceptanceService,
    private val ratchet: ConversationRatchetService,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var retryJob: Job? = null
    private var transport: MeshTransport? = null
    private var sendService: MessageSendService? = null
    private var receiveService: MessageReceiveService? = null
    private var deliveryService: MessageDeliveryService? = null
    private var receiptService: MessageReceiptService? = null

    val acceptanceService: AgreementKeyAcceptanceService
        get() = agreementKeyAcceptanceService

    /** Returns null when this installation has no device identity yet. */
    suspend fun start(): MeshTransport? {
        val identity = deviceKeyManager.getPublicIdentity() ?: return null
        val current = transport
            ?: BleMeshTransport(context, identity.keyId).also { transport = it }
        val sender = MessageSendService(
            transport = current,
            cipherSuite = cipherSuite,
            repository = repository,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        sendService = sender
        receiveService = MessageReceiveService(
            cipherSuite = cipherSuite,
            repository = repository,
            agreementKeys = agreementKeys,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        deliveryService = MessageDeliveryService(repository, agreementKeys, sender)
        receiptService = MessageReceiptService(
            transport = current,
            cipherSuite = cipherSuite,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        current.start()
        if (retryJob == null) {
            retryJob = scope.launch {
                while (isActive) {
                    delay(RETRY_INTERVAL_MILLIS)
                    runCatching { deliveryService?.flushAll() }
                }
            }
        }
        return current
    }

    suspend fun stop() {
        retryJob?.cancel()
        retryJob = null
        transport?.stop()
    }

    fun sendService(): MessageSendService? = sendService

    fun receiveService(): MessageReceiveService? = receiveService

    fun deliveryService(): MessageDeliveryService? = deliveryService

    fun receiptService(): MessageReceiptService? = receiptService

    private companion object {
        const val RETRY_INTERVAL_MILLIS = 30_000L
    }
}
