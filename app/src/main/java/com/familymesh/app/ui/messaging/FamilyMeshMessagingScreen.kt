package com.familymesh.app.ui.messaging

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.app.mesh.MeshRadio
import com.familymesh.app.mesh.MeshRuntime
import com.familymesh.core.common.domain.DeviceRemovalResult
import com.familymesh.core.common.domain.DeviceRemovalService
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyLeaveResult
import com.familymesh.core.common.domain.FamilyLeaveService
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.AgreementKeyBindingIssuer
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.SignedDeviceRemovalNoticeTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.messaging.AgreementKeyAcceptanceResult
import com.familymesh.core.messaging.IncomingMessageResult
import com.familymesh.core.messaging.MessageDeliveryResult
import com.familymesh.core.messaging.OutgoingMessageResult
import com.familymesh.core.messaging.RemovalNoticeAcceptanceResult
import com.familymesh.core.messaging.RemovalNoticeAcceptanceService
import com.familymesh.core.messaging.RemovalPropagationResult
import com.familymesh.core.messaging.RemovalPropagationService
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import java.util.Base64
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Family chat over the implemented mesh stack.
 *
 * The screen is honest about its state: it shows whether the radio is running,
 * whether the peer agreement key is known, and whether a message was sent,
 * queued, or refused. A peer can only be messaged after its signed agreement
 * key was verified and stored.
 */
@Composable
fun FamilyMeshMessagingScreen(onBack: () -> Unit) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runtime: MeshRuntime = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val agreementKeyManager: DeviceAgreementKeyManager = koinInject()
    val bindingIssuer: AgreementKeyBindingIssuer = koinInject()
    val agreementKeys: PeerAgreementKeyRepository = koinInject()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val messagingRepository: MessagingRepository = koinInject()
    val removalService: DeviceRemovalService = koinInject()
    val leaveService: FamilyLeaveService = koinInject()
    val propagationService: RemovalPropagationService = koinInject()
    val noticeAcceptanceService: RemovalNoticeAcceptanceService = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    var familySpaceId by remember { mutableStateOf("") }
    var peerDeviceKeyId by remember { mutableStateOf("") }
    var transport by remember { mutableStateOf<MeshTransport?>(null) }
    val bluetoothOffText = stringResource(R.string.chat_radio_bt_off)
    var radioStatus by remember { mutableStateOf(bluetoothOffText) }
    var ownBindingText by remember { mutableStateOf("") }
    var importedBindingText by remember { mutableStateOf("") }
    var keyStatus by remember { mutableStateOf<String?>(null) }
    var body by remember { mutableStateOf("") }
    var sendStatus by remember { mutableStateOf<String?>(null) }
    var receivedCount by remember { mutableStateOf(0) }
    var leaveName by remember { mutableStateOf("") }
    var onlinePeers by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(transport) {
        val current = transport ?: return@LaunchedEffect
        current.observePeers().collect { peers ->
            onlinePeers = peers.map { it.deviceKeyId }.toSet()
        }
    }

    LaunchedEffect(families) {
        if (familySpaceId.isBlank() && families.isNotEmpty()) {
            familySpaceId = families.first().id
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        scope.launch {
            val started = runtime.start()
            transport = started
            radioStatus = when {
                started != null -> context.getString(R.string.chat_radio_bt_on)
                runtime.activeRadio() != null ->
                    context.getString(R.string.chat_radio_already_active, runtime.activeRadio()?.name)
                else -> context.getString(R.string.chat_radio_no_identity)
            }
        }
    }

    val wifiDirectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        scope.launch {
            val started = runtime.start(MeshRadio.WIFI_DIRECT)
            transport = started
            radioStatus = when {
                started != null -> context.getString(R.string.chat_radio_wifi_on)
                runtime.activeRadio() != null ->
                    context.getString(R.string.chat_radio_already_active, runtime.activeRadio()?.name)
                else -> context.getString(R.string.chat_radio_no_identity)
            }
        }
    }

    LaunchedEffect(transport, familySpaceId) {
        val current = transport ?: return@LaunchedEffect
        val receiver = runtime.receiveService() ?: return@LaunchedEffect
        if (familySpaceId.isBlank()) return@LaunchedEffect
        current.observeInbound().collect { inbound ->
            val result = receiver.receive(
                familySpaceId = familySpaceId,
                inbound = inbound,
                nowEpochMillis = System.currentTimeMillis(),
            )
            when (result) {
                is IncomingMessageResult.Stored -> {
                    receivedCount += 1
                    val peerKey = agreementKeys.findAgreementKey(
                        familySpaceId = familySpaceId,
                        deviceKeyId = result.message.senderDeviceKeyId,
                    )
                    if (peerKey != null) {
                        runtime.receiptService()?.sendReceipt(
                            familySpaceId = familySpaceId,
                            peerDeviceKeyId = result.message.senderDeviceKeyId,
                            peerAgreementPublicKeyBytes = peerKey,
                            messageId = result.message.id,
                            receivedAtEpochMillis = System.currentTimeMillis(),
                        )
                    }
                }
                is IncomingMessageResult.ReceiptApplied -> receivedCount += 1
                is IncomingMessageResult.RemovalNoticeReceived -> {
                    val notice = try {
                        SignedDeviceRemovalNoticeTextCodec.decode(result.noticeText)
                    } catch (_: Exception) {
                        null
                    }
                    keyStatus = if (notice == null) {
                        "اعلان حذف دستگاه نامعتبر بود."
                    } else {
                        when (
                            noticeAcceptanceService.accept(
                                notice = notice,
                                nowEpochMillis = System.currentTimeMillis(),
                            )
                        ) {
                            is RemovalNoticeAcceptanceResult.Removed ->
                                "اعلان مالک رسید؛ دستگاه حذف شد."
                            is RemovalNoticeAcceptanceResult.AlreadyRemoved ->
                                "این دستگاه از قبل حذف شده بود."
                            RemovalNoticeAcceptanceResult.UnknownFamily ->
                                "اعلان برای خانواده‌ای است که اینجا ثبت نشده."
                            RemovalNoticeAcceptanceResult.InvalidNotice ->
                                "امضای اعلان حذف تأیید نشد."
                            RemovalNoticeAcceptanceResult.SignerIsNotThePinnedOwner ->
                                "فرستنده مالک اولیه‌ی این خانواده نیست."
                            RemovalNoticeAcceptanceResult.NoticeExpired ->
                                "اعلان حذف منقضی شده است."
                            RemovalNoticeAcceptanceResult.Refused ->
                                "حذف دستگاه پذیرفته نشد."
                            RemovalNoticeAcceptanceResult.Unavailable ->
                                "اعمال اعلان حذف ناموفق بود."
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    val devices by finalizationRepository
        .observeAuthenticatedDevices(familySpaceId)
        .collectAsState(initial = emptyList())
    val conversations by messagingRepository
        .observeConversations(familySpaceId)
        .collectAsState(initial = emptyList())
    val conversation = conversations.firstOrNull { it.peerDeviceKeyId == peerDeviceKeyId }
    val messageFlow = remember(conversation?.id, familySpaceId) {
        conversation?.let { messagingRepository.observeMessages(it.id) }
            ?: flowOf(emptyList<ChatMessage>())
    }
    val messages by messageFlow.collectAsState(initial = emptyList<ChatMessage>())

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }

            Text(radioStatus, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_ADVERTISE,
                            Manifest.permission.BLUETOOTH_CONNECT,
                        )
                    )
                }
            ) { Text(stringResource(R.string.chat_enable_bt)) }
            Button(
                onClick = {
                    val permissions = if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
                    } else {
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                    wifiDirectLauncher.launch(permissions)
                }
            ) { Text(stringResource(R.string.chat_enable_wifi)) }
            Text(
                text = stringResource(R.string.chat_radio_one_path),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(stringResource(R.string.chat_family), fontWeight = FontWeight.SemiBold)
            if (families.isEmpty()) {
                Text(stringResource(R.string.chat_create_family_first))
            }
            families.forEach { family ->
                OutlinedButton(onClick = { familySpaceId = family.id }) {
                    Text(
                        if (family.id == familySpaceId) "✓ ${family.name}" else family.name
                    )
                }
            }

            Text(stringResource(R.string.chat_leave_section), fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = leaveName,
                onValueChange = { leaveName = it },
                label = { Text(stringResource(R.string.chat_leave_confirm)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    if (familySpaceId.isBlank()) {
                        keyStatus = context.getString(R.string.chat_choose_family_first)
                    } else {
                        scope.launch {
                            keyStatus = when (
                                val result = leaveService.leave(familySpaceId, leaveName)
                            ) {
                                is FamilyLeaveResult.Left ->
                                    if (result.fullyCleanedUp) {
                                        context.getString(R.string.chat_left_cleaned)
                                    } else {
                                        context.getString(R.string.chat_left_partial)
                                    }
                                FamilyLeaveResult.UnknownFamily ->
                                    context.getString(R.string.chat_leave_unknown)
                                FamilyLeaveResult.ConfirmationMismatch ->
                                    context.getString(R.string.chat_leave_mismatch)
                                FamilyLeaveResult.Unavailable ->
                                    context.getString(R.string.chat_leave_failed)
                            }
                        }
                    }
                }
            ) { Text(stringResource(R.string.chat_leave)) }
            Text(
                text = stringResource(R.string.chat_leave_note),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(stringResource(R.string.chat_my_key_section), fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val identity = deviceKeyManager.getPublicIdentity()
                            if (identity == null) {
                                keyStatus = context.getString(R.string.chat_no_identity)
                                return@launch
                            }
                            val agreementKey = agreementKeyManager.getAgreementPublicKey()
                                ?: agreementKeyManager.createAgreementKey()
                            val binding = bindingIssuer.bind(
                                deviceKeyId = identity.keyId,
                                agreementKey = agreementKey,
                                createdAtEpochMillis = System.currentTimeMillis(),
                            )
                            ownBindingText = AgreementKeyBindingTextCodec.encode(binding)
                            keyStatus = context.getString(R.string.chat_key_created)
                        } catch (_: Exception) {
                            keyStatus = context.getString(R.string.chat_key_failed)
                        }
                    }
                }
            ) { Text(stringResource(R.string.chat_show_my_key)) }
            if (ownBindingText.isNotEmpty()) {
                Text(ownBindingText, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(ownBindingText))
                        keyStatus = context.getString(R.string.chat_key_copied)
                    }
                ) { Text(stringResource(R.string.chat_copy_key)) }
            }
            keyStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            Text(stringResource(R.string.chat_devices), fontWeight = FontWeight.SemiBold)
            if (peerDeviceKeyId.isNotEmpty()) {
                val peerOnline = peerDeviceKeyId in onlinePeers
                val queuedForPeer = messages.count {
                    it.outgoing && it.deliveryState == MessageDeliveryState.QUEUED
                }
                val onlineText = stringResource(R.string.chat_peer_online)
                val queuedText = stringResource(R.string.chat_peer_offline_queued, queuedForPeer)
                val offlineText = stringResource(R.string.chat_peer_offline)
                Text(
                    text = if (peerOnline) onlineText else if (queuedForPeer > 0) queuedText else offlineText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (devices.isEmpty()) {
                Text(stringResource(R.string.chat_no_devices))
            }
            devices.forEach { device ->
                OutlinedButton(onClick = { peerDeviceKeyId = device.deviceKeyId }) {
                    Text(
                        if (device.deviceKeyId == peerDeviceKeyId) {
                            "✓ ${shortKey(device.deviceKeyId)}"
                        } else {
                            shortKey(device.deviceKeyId)
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (peerDeviceKeyId.isBlank() || peerDeviceKeyId != device.deviceKeyId) {
                            keyStatus = context.getString(R.string.chat_select_device_first)
                        } else {
                            scope.launch {
                                val identity = deviceKeyManager.getPublicIdentity()
                                if (identity == null) {
                                    keyStatus = context.getString(R.string.chat_no_identity)
                                    return@launch
                                }
                                keyStatus = when (
                                    val removal = removalService.remove(
                                        familySpaceId = familySpaceId,
                                        actorDeviceKeyId = identity.keyId,
                                        targetDeviceKeyId = device.deviceKeyId,
                                    )
                                ) {
                                    DeviceRemovalResult.Removed -> {
                                        val radio = transport
                                        if (radio == null) {
                                            context.getString(R.string.chat_removed)
                                        } else {
                                            when (
                                                val propagation = propagationService.propagate(
                                                    familySpaceId = familySpaceId,
                                                    removedDeviceKeyId = device.deviceKeyId,
                                                    nowEpochMillis = System.currentTimeMillis(),
                                                )
                                            ) {
                                                is RemovalPropagationResult.Propagated -> {
                                                    var sent = 0
                                                    propagation.envelopes.forEach { envelope ->
                                                        if (radio.send(
                                                                envelope.peerDeviceKeyId,
                                                                envelope.sealedText.toByteArray(),
                                                            ) is MeshSendResult.Sent
                                                        ) {
                                                            sent += 1
                                                        }
                                                    }
                                                    context.getString(R.string.chat_removed_propagated, sent)
                                                }
                                                RemovalPropagationResult.NoRecipients ->
                                                    context.getString(R.string.chat_removed_no_recipients)
                                                RemovalPropagationResult.NotTheOwner ->
                                                    context.getString(R.string.chat_removed_not_owner)
                                                RemovalPropagationResult.NoDeviceIdentity ->
                                                    context.getString(R.string.chat_removed_no_identity)
                                                RemovalPropagationResult.InvalidRequest,
                                                RemovalPropagationResult.Unavailable,
                                                -> context.getString(R.string.chat_removed_not_propagated)
                                            }
                                        }
                                    }
                                    DeviceRemovalResult.NotAuthorized ->
                                        context.getString(R.string.chat_remove_not_authorized)
                                    DeviceRemovalResult.TargetIsOwner ->
                                        context.getString(R.string.chat_remove_target_owner)
                                    DeviceRemovalResult.TargetNotFound ->
                                        context.getString(R.string.chat_remove_not_found)
                                    DeviceRemovalResult.SelfRemovalRefused ->
                                        context.getString(R.string.chat_remove_self)
                                }
                            }
                        }
                    }
                ) { Text(stringResource(R.string.chat_remove_device)) }
            }

            OutlinedTextField(
                value = importedBindingText,
                onValueChange = { importedBindingText = it },
                label = { Text(stringResource(R.string.chat_peer_key)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    val device = devices.firstOrNull { it.deviceKeyId == peerDeviceKeyId }
                    val binding = try {
                        AgreementKeyBindingTextCodec.decode(importedBindingText.trim())
                    } catch (_: Exception) {
                        null
                    }
                    if (peerDeviceKeyId.isBlank() || device == null) {
                        keyStatus = context.getString(R.string.chat_select_peer_first)
                    } else if (binding == null) {
                        keyStatus = context.getString(R.string.chat_key_invalid)
                    } else {
                        scope.launch {
                            val signingKey = try {
                                Base64.getDecoder().decode(device.publicKeyBase64)
                            } catch (_: Exception) {
                                null
                            }
                            if (signingKey == null) {
                                keyStatus = context.getString(R.string.chat_peer_signing_key_invalid)
                                return@launch
                            }
                            val result = runtime.acceptanceService.accept(
                                familySpaceId = familySpaceId,
                                deviceKeyId = peerDeviceKeyId,
                                deviceSigningPublicKeyBytes = signingKey,
                                binding = binding,
                                nowEpochMillis = System.currentTimeMillis(),
                            )
                            keyStatus = when (result) {
                                AgreementKeyAcceptanceResult.Stored ->
                                    context.getString(R.string.chat_peer_key_stored)
                                AgreementKeyAcceptanceResult.Conflict ->
                                    context.getString(R.string.chat_peer_key_conflict)
                                AgreementKeyAcceptanceResult.AuthenticationFailed ->
                                    context.getString(R.string.chat_peer_key_auth_failed)
                                AgreementKeyAcceptanceResult.Rejected ->
                                    context.getString(R.string.chat_peer_key_rejected)
                            }
                        }
                    }
                }
            ) { Text(stringResource(R.string.chat_verify_peer_key)) }

            Text(stringResource(R.string.chat_messages), fontWeight = FontWeight.SemiBold)
            if (messages.isEmpty()) {
                Text(stringResource(R.string.chat_no_messages))
            }
            messages.forEach { message -> MessageRow(message) }

            val queuedCount = messages.count {
                it.outgoing && it.deliveryState == MessageDeliveryState.QUEUED
            }
            if (queuedCount > 0) {
                Text(
                    text = stringResource(R.string.chat_queued, queuedCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = {
                        if (familySpaceId.isBlank() || peerDeviceKeyId.isBlank()) {
                            sendStatus = context.getString(R.string.chat_choose_family_and_peer)
                        } else {
                            scope.launch {
                                val delivery = runtime.deliveryService()
                                if (delivery == null) {
                                    sendStatus = context.getString(R.string.chat_delivery_not_ready)
                                    return@launch
                                }
                                sendStatus = when (
                                    val result = delivery.flush(
                                        familySpaceId = familySpaceId,
                                        peerDeviceKeyId = peerDeviceKeyId,
                                        nowEpochMillis = System.currentTimeMillis(),
                                    )
                                ) {
                                    is MessageDeliveryResult.Flushed ->
                                        context.getString(R.string.chat_flushed, result.sent, result.remaining)
                                    MessageDeliveryResult.MissingPeerKey ->
                                        context.getString(R.string.chat_peer_key_missing)
                                }
                            }
                        }
                    }
                ) { Text(stringResource(R.string.chat_retry_send)) }
            }

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(stringResource(R.string.chat_message_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val currentTransport = transport
                    val peerKeyId = peerDeviceKeyId
                    val family = familySpaceId
                    val text = body
                    if (currentTransport == null) {
                        sendStatus = context.getString(R.string.chat_radio_bt_off)
                    } else if (family.isBlank() || peerKeyId.isBlank()) {
                        sendStatus = context.getString(R.string.chat_choose_family_and_peer)
                    } else if (text.isBlank()) {
                        sendStatus = context.getString(R.string.chat_empty_message)
                    } else {
                        scope.launch {
                            val peerAgreementKey = agreementKeys.findAgreementKey(family, peerKeyId)
                            if (peerAgreementKey == null) {
                                sendStatus = context.getString(R.string.chat_peer_key_missing)
                                return@launch
                            }
                            val service = runtime.sendService()
                            if (service == null) {
                                sendStatus = context.getString(R.string.chat_delivery_not_ready)
                                return@launch
                            }
                            val result = service.send(
                                familySpaceId = family,
                                peerDeviceKeyId = peerKeyId,
                                peerAgreementPublicKeyBytes = peerAgreementKey,
                                body = text,
                                sentAtEpochMillis = System.currentTimeMillis(),
                            )
                            sendStatus = when (result) {
                                is OutgoingMessageResult.Sent -> {
                                    body = ""
                                    context.getString(R.string.chat_sent)
                                }
                                is OutgoingMessageResult.Queued -> {
                                    body = ""
                                    context.getString(R.string.chat_queued_peer_unreachable)
                                }
                                is OutgoingMessageResult.Failed -> context.getString(R.string.chat_send_failed)
                                OutgoingMessageResult.InvalidRequest -> context.getString(R.string.chat_invalid_request)
                                OutgoingMessageResult.NoDeviceIdentity -> context.getString(R.string.chat_no_identity)
                                OutgoingMessageResult.KeyUnavailable -> context.getString(R.string.chat_key_unavailable)
                            }
                        }
                    }
                }
            ) { Text(stringResource(R.string.chat_send)) }
            sendStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text(
                text = stringResource(R.string.chat_received_session, receivedCount),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun MessageRow(message: ChatMessage) {
    val clipboardManager = LocalClipboardManager.current
    val sentTime = remember(message.sentAtEpochMillis) {
        java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
            .format(java.util.Date(message.sentAtEpochMillis))
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(message.body)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (message.outgoing) {
                        stringResource(R.string.chat_message_outgoing, message.deliveryState.name)
                    } else {
                        stringResource(R.string.chat_message_incoming)
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(sentTime, style = MaterialTheme.typography.labelSmall)
                OutlinedButton(
                    onClick = { clipboardManager.setText(AnnotatedString(message.body)) },
                ) { Text(stringResource(R.string.chat_copy_message)) }
            }
        }
    }
}

private fun shortKey(value: String): String =
    if (value.length <= 12) value else value.take(12) + "…"
