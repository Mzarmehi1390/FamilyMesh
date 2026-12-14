package com.familymesh.app.ui.messaging

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.mesh.MeshEvent
import com.familymesh.app.mesh.MeshRadio
import com.familymesh.app.mesh.MeshRuntime
import com.familymesh.app.mesh.isBluetoothEnabled
import com.familymesh.core.common.domain.DeviceRemovalResult
import com.familymesh.core.common.domain.DeviceRemovalService
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyLeaveResult
import com.familymesh.core.common.domain.FamilyLeaveService
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.AttachmentCodec
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.MessageAttachment
import com.familymesh.core.common.domain.messaging.MessageAttachmentKind
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessageDeletionStore
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.OutgoingAttachment
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.common.domain.messaging.ReplyQuoteCodec
import com.familymesh.core.crypto.AgreementKeyBindingIssuer
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.designsystem.AvatarShape
import com.familymesh.core.designsystem.BubbleShapeIncoming
import com.familymesh.core.designsystem.BubbleShapeOutgoing
import com.familymesh.core.designsystem.ComposerShape
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.NeuIconSurface
import com.familymesh.core.designsystem.NeuSurface
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.chatColors
import com.familymesh.core.designsystem.neuRaised
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.messaging.AgreementKeyAcceptanceResult
import com.familymesh.core.messaging.MessageDeliveryResult
import com.familymesh.core.messaging.OutgoingMessageResult
import com.familymesh.core.messaging.RemovalNoticeAcceptanceResult
import com.familymesh.core.messaging.RemovalPropagationResult
import com.familymesh.core.messaging.RemovalPropagationService
import com.familymesh.core.storage.RelaySettings
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The family conversation, laid out as a chat.
 *
 * The screen keeps the chat in front and the technical actions behind the
 * header's menu: the radio, the family, the peer, the agreement keys, removal,
 * and leaving. Every statement the logic layer makes about its own limits is
 * still shown there.
 */
@Composable
fun FamilyMeshChatScreen(
    initialFamilySpaceId: String,
    initialPeerDeviceKeyId: String,
    onBack: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val colors = chatColors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val runtime: MeshRuntime = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val agreementKeyManager: DeviceAgreementKeyManager = koinInject()
    val bindingIssuer: AgreementKeyBindingIssuer = koinInject()
    val agreementKeys: PeerAgreementKeyRepository = koinInject()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val messagingRepository: MessagingRepository = koinInject()
    val messageDeletion: MessageDeletionStore = koinInject()
    val removalService: DeviceRemovalService = koinInject()
    val leaveService: FamilyLeaveService = koinInject()
    val propagationService: RemovalPropagationService = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    var familySpaceId by remember(initialFamilySpaceId) { mutableStateOf(initialFamilySpaceId) }
    var peerDeviceKeyId by remember(initialPeerDeviceKeyId) { mutableStateOf(initialPeerDeviceKeyId) }
    var transport by remember { mutableStateOf<MeshTransport?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showVerification by remember { mutableStateOf(false) }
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
    var showAttachMenu by remember { mutableStateOf(false) }
    val tooLargeText = stringResource(R.string.chat_attachment_too_large)
    val readFailedText = stringResource(R.string.chat_attachment_read_failed)
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }
    var recordSeconds by remember { mutableStateOf(0) }
    val isRecording = recorder != null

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

    // The Bluetooth start, as one value so the launchers and the button can
    // all reach it: ask for the permissions, then open the radio.
    val bluetoothPermissions = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
    )
    // Android's back button closes what is on top first: the verification
    // sheet, the settings, and then the chat itself.
    androidx.activity.compose.BackHandler {
        when {
            showVerification -> showVerification = false
            showSettings -> showSettings = false
            else -> onBack()
        }
    }
    val startBluetoothRadio: () -> Unit = {
        scope.launch {
            val started = runtime.start()
            transport = started ?: runtime.activeTransport()
            radioStatus = radioStatusFor(
                context = context,
                started = started != null,
                active = runtime.activeRadio(),
                requested = MeshRadio.BLUETOOTH_LE,
                transport = transport,
                onText = R.string.chat_radio_bt_on,
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        if (granted.values.any { it }) {
            startBluetoothRadio()
        } else {
            radioStatus = bluetoothOffText
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (isBluetoothEnabled(context)) {
            permissionLauncher.launch(bluetoothPermissions)
        } else {
            radioStatus = bluetoothOffText
        }
    }

    fun startBluetooth() {
        // The adapter state is checked before anything else: an off Bluetooth
        // says so plainly, and the system's enable prompt is one tap away.
        if (isBluetoothEnabled(context)) {
            permissionLauncher.launch(bluetoothPermissions)
        } else {
            radioStatus = bluetoothOffText
            enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    val wifiDirectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        scope.launch {
            val started = runtime.start(MeshRadio.WIFI_DIRECT)
            transport = started ?: runtime.activeTransport()
            radioStatus = radioStatusFor(
                context = context,
                started = started != null,
                active = runtime.activeRadio(),
                requested = MeshRadio.WIFI_DIRECT,
                transport = transport,
                onText = R.string.chat_radio_wifi_on,
            )
        }
    }

    // The relay endpoint: read from the persisted relay settings, and ask for
    // it in a dialog when the user enables the internet radio without one.
    val relaySettings: RelaySettings = koinInject()
    val relayEndpoint by relaySettings.observeEndpoint().collectAsState(initial = "")
    var relayEndpointDraft by remember { mutableStateOf("") }
    var showRelayDialog by remember { mutableStateOf(false) }

    fun startRelayRadio() {
        scope.launch {
            val endpoint = relayEndpoint.trim()
            if (endpoint.isBlank()) {
                showRelayDialog = true
                return@launch
            }
            val started = runtime.start(MeshRadio.INTERNET_RELAY)
            transport = started ?: runtime.activeTransport()
            radioStatus = radioStatusFor(
                context = context,
                started = started != null,
                active = runtime.activeRadio(),
                requested = MeshRadio.INTERNET_RELAY,
                transport = transport,
                onText = R.string.chat_relay_on,
            )
        }
    }

    // The runtime owns the inbound loop; this screen only reads what it did.
    // The peer on screen is recorded so a message from it raises no notification.
    DisposableEffect(peerDeviceKeyId) {
        runtime.viewedPeerDeviceKeyId = peerDeviceKeyId.ifBlank { null }
        onDispose { runtime.viewedPeerDeviceKeyId = null }
    }
    // Opening the conversation is the local read: every incoming message loses
    // its unread mark, so a chat-list row counts only what was seen elsewhere.
    // When messages were unread, a sealed read receipt also goes to the peer
    // (ADR 0024 extension) so its outgoing bubbles may turn READ; best effort,
    // and only on this pairwise conversation.
    LaunchedEffect(familySpaceId, peerDeviceKeyId) {
        if (familySpaceId.isNotBlank()) {
            val unread = messagingRepository.markIncomingRead(
                familySpaceId = familySpaceId,
                peerDeviceKeyId = peerDeviceKeyId,
                readAtEpochMillis = System.currentTimeMillis(),
            )
            if (unread > 0 && peerDeviceKeyId.isNotBlank()) {
                scope.launch {
                    runtime.sendReadReceipt(
                        familySpaceId = familySpaceId,
                        peerDeviceKeyId = peerDeviceKeyId,
                        readUpToEpochMillis = System.currentTimeMillis(),
                    )
                }
            }
        }
    }
    // Leaving the chat while a voice note records must release the microphone
    // and drop the temporary file; nothing else would stop the recorder.
    DisposableEffect(Unit) {
        onDispose {
            recorder?.let { runCatching { it.stop() }; runCatching { it.release() } }
            recordFile?.let { runCatching { it.delete() } }
            recorder = null
            recordFile = null
        }
    }
    LaunchedEffect(Unit) {
        runtime.events.collect { event ->
            when (event) {
                MeshEvent.MessageStored -> receivedCount += 1
                MeshEvent.ReceiptApplied -> receivedCount += 1
                is MeshEvent.RekeyApplied -> keyStatus = context.getString(
                    if (event.applied) R.string.chat_rekey_applied else R.string.chat_rekey_invalid,
                )
                is MeshEvent.RemovalHandled -> keyStatus = removalStatus(context, event.result)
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
    val isGroup = peerDeviceKeyId.isBlank() && familySpaceId.isNotBlank()
    val messageFlow = remember(conversation?.id, familySpaceId, isGroup, conversations) {
        if (isGroup) {
            // The family conversation is every pairwise conversation merged:
            // one message goes to each member, the view shows them together.
            val flows = conversations.map { messagingRepository.observeMessages(it.id) }
            if (flows.isEmpty()) {
                flowOf(emptyList<ChatMessage>())
            } else {
                kotlinx.coroutines.flow.combine(*flows.toTypedArray()) { lists ->
                    lists.toList().flatten()
                        .sortedWith(compareBy({ it.sentAtEpochMillis }, { it.id }))
                }
            }
        } else {
            conversation?.let { messagingRepository.observeMessages(it.id) }
                ?: flowOf(emptyList<ChatMessage>())
        }
    }
    val messages by messageFlow.collectAsState(initial = emptyList<ChatMessage>())
    val queuedCount = messages.count {
        it.outgoing && it.deliveryState == MessageDeliveryState.QUEUED
    }
    val peerOnline = !isGroup && peerDeviceKeyId in onlinePeers
    val familyName = families.firstOrNull { it.id == familySpaceId }?.name
        ?: context.getString(R.string.chat_family)
    val peerName = devices.firstOrNull { it.deviceKeyId == peerDeviceKeyId }
        ?.displayName
        .orEmpty()
        .ifBlank { familyName }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var messageToDelete by remember { mutableStateOf<ChatMessage?>(null) }
    var messageActions by remember { mutableStateOf<ChatMessage?>(null) }
    var messageActionsSender by remember { mutableStateOf<String?>(null) }
    // The quote a long-press picked up: its message and the sender name as this
    // device shows it, which is display text, never a verified identity.
    var replyTarget by remember {
        mutableStateOf<Pair<ChatMessage, String>?>(null)
    }
    val visibleMessages = remember(messages, searchQuery) {
        messagesMatching(messages, searchQuery)
    }
    val chatItems = remember(visibleMessages, context, isGroup, devices) {
        buildChatItems(
            context = context,
            messages = visibleMessages,
            senderNames = if (isGroup) {
                devices.associate { device ->
                    device.deviceKeyId to device.displayName.ifBlank { device.deviceKeyId.take(12) }
                }
            } else {
                emptyMap()
            },
        )
    }

    LaunchedEffect(chatItems.size) {
        if (chatItems.isNotEmpty()) listState.animateScrollToItem(0)
    }

    fun startWifiDirect() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        wifiDirectLauncher.launch(permissions)
    }

    fun startLan() {
        scope.launch {
            val started = runtime.start(MeshRadio.LAN_TCP)
            transport = started ?: runtime.activeTransport()
            radioStatus = radioStatusFor(
                context = context,
                started = started != null,
                active = runtime.activeRadio(),
                requested = MeshRadio.LAN_TCP,
                transport = transport,
                onText = R.string.chat_radio_lan_on,
            )
        }
    }

    fun startP2p() {
        scope.launch {
            val started = runtime.start(MeshRadio.P2P)
            transport = started ?: runtime.activeTransport()
            radioStatus = radioStatusFor(
                context = context,
                started = started != null,
                active = runtime.activeRadio(),
                requested = MeshRadio.P2P,
                transport = transport,
                onText = R.string.chat_radio_p2p_on,
            )
        }
    }

    fun sendRelayEndpoint(endpoint: String) {
        scope.launch {
            relaySettings.setEndpoint(endpoint)
            radioStatus = context.getString(R.string.chat_relay_endpoint_saved)
            startRelayRadio()
        }
    }
    fun sendAttachmentBytes(kind: MessageAttachmentKind, name: String, bytes: ByteArray) {
        scope.launch {
            val service = runtime.sendService()
            if (service == null) {
                sendStatus = context.getString(R.string.chat_delivery_not_ready)
                return@launch
            }
            if (isGroup) {
                val ownKeyId = runCatching { deviceKeyManager.getPublicIdentity()?.keyId }.getOrNull()
                val targets = devices.filter { it.deviceKeyId != ownKeyId }
                if (targets.isEmpty()) {
                    sendStatus = context.getString(R.string.chat_group_no_members)
                    return@launch
                }
                var sent = 0
                var queued = 0
                var failed = 0
                for (target in targets) {
                    val key = agreementKeys.findAgreementKey(familySpaceId, target.deviceKeyId)
                        ?: run { failed += 1; continue }
                    when (
                        service.send(
                            familySpaceId = familySpaceId,
                            peerDeviceKeyId = target.deviceKeyId,
                            peerAgreementPublicKeyBytes = key,
                            body = "",
                            sentAtEpochMillis = System.currentTimeMillis(),
                            attachment = OutgoingAttachment(kind, name, bytes),
                        )
                    ) {
                        is OutgoingMessageResult.Sent -> sent += 1
                        is OutgoingMessageResult.Queued -> queued += 1
                        else -> failed += 1
                    }
                }
                sendStatus = context.getString(R.string.chat_group_result, sent, queued, failed)
                return@launch
            }
            val peerAgreementKey = agreementKeys.findAgreementKey(familySpaceId, peerDeviceKeyId)
            if (peerAgreementKey == null) {
                sendStatus = context.getString(R.string.chat_peer_key_missing)
                return@launch
            }
            sendStatus = when (
                val result = service.send(
                    familySpaceId = familySpaceId,
                    peerDeviceKeyId = peerDeviceKeyId,
                    peerAgreementPublicKeyBytes = peerAgreementKey,
                    body = "",
                    sentAtEpochMillis = System.currentTimeMillis(),
                    attachment = OutgoingAttachment(kind, name, bytes),
                )
            ) {
                is OutgoingMessageResult.Sent -> context.getString(R.string.chat_sent)
                is OutgoingMessageResult.Queued ->
                    context.getString(R.string.chat_queued_peer_unreachable)
                is OutgoingMessageResult.Failed -> context.getString(R.string.chat_send_failed)
                OutgoingMessageResult.InvalidRequest ->
                    context.getString(R.string.chat_invalid_request)
                OutgoingMessageResult.NoDeviceIdentity ->
                    context.getString(R.string.chat_no_identity)
                OutgoingMessageResult.KeyUnavailable ->
                    context.getString(R.string.chat_key_unavailable)
            }
        }
    }

    fun sendAttachment(uri: Uri, kind: MessageAttachmentKind) {
        if (transport == null) {
            sendStatus = context.getString(R.string.chat_radio_bt_off)
            return
        }
        if (familySpaceId.isBlank() || peerDeviceKeyId.isBlank()) {
            sendStatus = context.getString(R.string.chat_choose_family_and_peer)
            return
        }
        scope.launch {
            val bytes = when (val read = readAttachment(context, uri, kind)) {
                is AttachmentRead.Content -> read.bytes
                AttachmentRead.TooLarge -> {
                    sendStatus = tooLargeText
                    return@launch
                }
                AttachmentRead.Unavailable -> {
                    sendStatus = readFailedText
                    return@launch
                }
            }
            val name = if (kind == MessageAttachmentKind.IMAGE) {
                "photo-" + System.currentTimeMillis() + ".jpg"
            } else {
                val raw = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
                    .take(MessageAttachment.MAX_NAME_CHARS)
                    .trim()
                if (raw.isBlank()) "file" else raw
            }
            sendAttachmentBytes(kind, name, bytes)
        }
    }

    fun startVoiceRecording() {
        val file = File(context.cacheDir, "voice-" + System.currentTimeMillis() + ".amr")
        try {
            recorder = startRecorder(context, file)
            recordFile = file
            recordSeconds = 0
        } catch (_: Exception) {
            runCatching { file.delete() }
            recorder = null
            recordFile = null
            sendStatus = context.getString(R.string.chat_voice_failed)
        }
    }

    fun stopVoiceRecording(send: Boolean) {
        val current = recorder
        val file = recordFile
        recorder = null
        recordFile = null
        val captured = try {
            current?.stop()
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { current?.release() }
        }
        recordSeconds = 0
        if (!send || !captured || file == null) {
            runCatching { file?.delete() }
            if (send) sendStatus = context.getString(R.string.chat_voice_failed)
            return
        }
        val bytes = runCatching { file.readBytes() }.getOrNull()
        runCatching { file.delete() }
        if (bytes == null) {
            sendStatus = readFailedText
            return
        }
        if (bytes.size > AttachmentCodec.MAX_CONTENT_BYTES) {
            sendStatus = tooLargeText
            return
        }
        sendAttachmentBytes(
            MessageAttachmentKind.VOICE,
            "voice-" + System.currentTimeMillis() + ".amr",
            bytes,
        )
    }

    val micPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startVoiceRecording() else sendStatus = readFailedText
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000)
            recordSeconds += 1
            if (recordSeconds >= MAX_VOICE_SECONDS) {
                stopVoiceRecording(send = true)
                break
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { sendAttachment(it, MessageAttachmentKind.IMAGE) } }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { sendAttachment(it, MessageAttachmentKind.FILE) } }

    fun replyExcerpt(message: ChatMessage): String = message.attachment?.let {
        when (it.kind) {
            MessageAttachmentKind.IMAGE -> context.getString(R.string.chat_photo)
            MessageAttachmentKind.FILE -> it.fileName
            MessageAttachmentKind.VOICE -> context.getString(R.string.chat_attach_voice)
        }
    } ?: message.body.take(ReplyQuoteCodec.MAX_EXCERPT_CHARS)

    /** The outgoing body with the quote record on top, or null when it fails. */
    fun replyBody(text: String): String? {
        val target = replyTarget ?: return text
        return try {
            ReplyQuoteCodec.encode(
                ReplyQuoteCodec.Quote(senderName = target.second, excerpt = replyExcerpt(target.first)),
                text,
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun sendGroupText(text: String) {
        scope.launch {
            val service = runtime.sendService()
            if (service == null) {
                sendStatus = context.getString(R.string.chat_delivery_not_ready)
                return@launch
            }
            val ownKeyId = runCatching { deviceKeyManager.getPublicIdentity()?.keyId }.getOrNull()
            val targets = devices.filter { it.deviceKeyId != ownKeyId }
            if (targets.isEmpty()) {
                sendStatus = context.getString(R.string.chat_group_no_members)
                return@launch
            }
            var sent = 0
            var queued = 0
            var failed = 0
            for (target in targets) {
                val key = agreementKeys.findAgreementKey(familySpaceId, target.deviceKeyId)
                    ?: run { failed += 1; continue }
                when (
                    service.send(
                        familySpaceId = familySpaceId,
                        peerDeviceKeyId = target.deviceKeyId,
                        peerAgreementPublicKeyBytes = key,
                        body = text,
                        sentAtEpochMillis = System.currentTimeMillis(),
                    )
                ) {
                    is OutgoingMessageResult.Sent -> sent += 1
                    is OutgoingMessageResult.Queued -> queued += 1
                    else -> failed += 1
                }
            }
            body = ""
            replyTarget = null
            sendStatus = context.getString(R.string.chat_group_result, sent, queued, failed)
        }
    }

    fun sendMessage() {
        val currentTransport = transport
        val peerKeyId = peerDeviceKeyId
        val family = familySpaceId
        val text = body
        val composed = if (text.isBlank()) "" else replyBody(text) ?: ""
        when {
            currentTransport == null -> sendStatus = context.getString(R.string.chat_radio_bt_off)
            family.isBlank() || (peerKeyId.isBlank() && !isGroup) ->
                sendStatus = context.getString(R.string.chat_choose_family_and_peer)
            text.isBlank() -> sendStatus = context.getString(R.string.chat_empty_message)
            composed.isBlank() || composed.length > ReplyQuoteCodec.MAX_TOTAL_BODY_CHARS ->
                sendStatus = context.getString(R.string.chat_reply_too_long)
            peerKeyId.isBlank() -> {
                if (isGroup) sendGroupText(composed)
            }
            else -> scope.launch {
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
                    body = composed,
                    sentAtEpochMillis = System.currentTimeMillis(),
                )
                sendStatus = when (result) {
                    is OutgoingMessageResult.Sent -> {
                        body = ""
                        replyTarget = null
                        context.getString(R.string.chat_sent)
                    }
                    is OutgoingMessageResult.Queued -> {
                        body = ""
                        replyTarget = null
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

    fun retryQueued() {
        when {
            familySpaceId.isBlank() || (peerDeviceKeyId.isBlank() && !isGroup) ->
                sendStatus = context.getString(R.string.chat_choose_family_and_peer)
            else -> scope.launch {
                val delivery = runtime.deliveryService()
                if (delivery == null) {
                    sendStatus = context.getString(R.string.chat_delivery_not_ready)
                    return@launch
                }
                if (isGroup) {
                    var totalSent = 0
                    var remaining = 0
                    for (groupConversation in conversations) {
                        when (
                            val flushed = delivery.flush(
                                familySpaceId = familySpaceId,
                                peerDeviceKeyId = groupConversation.peerDeviceKeyId,
                                nowEpochMillis = System.currentTimeMillis(),
                            )
                        ) {
                            is MessageDeliveryResult.Flushed -> {
                                totalSent += flushed.sent
                                remaining += flushed.remaining
                            }
                            MessageDeliveryResult.MissingPeerKey -> Unit
                        }
                    }
                    sendStatus = context.getString(R.string.chat_flushed, totalSent, remaining)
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

    if (showVerification) {
        PeerVerificationSheet(
            name = peerName,
            deviceKey = peerDeviceKeyId,
            myKeyText = ownBindingText,
            radioStatus = radioStatus,
            onStartBluetooth = { startBluetooth() },
            onStartLan = { startLan() },
            onStartP2p = { startP2p() },
            onStartRelay = { startRelayRadio() },
            onDismiss = { showVerification = false },
            onOpenSettings = {
                showVerification = false
                showSettings = true
            },
        )
    }

    if (showAttachMenu) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAttachMenu = false },
            confirmButton = {},
            dismissButton = {},
            title = { Text(stringResource(R.string.chat_attach)) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            showAttachMenu = false
                            photoPicker.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                    ) {
                        Text(stringResource(R.string.chat_attach_photo))
                    }
                    TextButton(
                        onClick = {
                            showAttachMenu = false
                            filePicker.launch(arrayOf("*/*"))
                        },
                    ) {
                        Text(stringResource(R.string.chat_attach_file))
                    }
                    TextButton(
                        onClick = {
                            showAttachMenu = false
                            micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        },
                    ) {
                        Text(stringResource(R.string.chat_attach_voice))
                    }
                }
            },
        )
    }

    if (showRelayDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRelayDialog = false },
            title = { Text(stringResource(R.string.chat_relay_endpoint_label)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.chat_relay_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = relayEndpointDraft,
                        onValueChange = { relayEndpointDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.chat_relay_endpoint_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = relayEndpointDraft.startsWith("wss://") ||
                        relayEndpointDraft.startsWith("ws://"),
                    onClick = {
                        showRelayDialog = false
                        sendRelayEndpoint(relayEndpointDraft)
                    },
                ) { Text(stringResource(R.string.welcome_start)) }
            },
            dismissButton = {
                TextButton(onClick = { showRelayDialog = false }) {
                    Text(stringResource(R.string.chat_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            ChatTopBar(
                title = peerName,
                subtitle = when {
                    isGroup -> context.getString(R.string.chat_group_subtitle)
                    peerDeviceKeyId.isBlank() -> context.getString(R.string.chat_choose_peer_hint)
                    peerOnline -> context.getString(R.string.chat_peer_online)
                    else -> context.getString(R.string.chat_peer_offline)
                },
                peerKey = if (peerDeviceKeyId.isBlank()) {
                    ""
                } else {
                    context.getString(R.string.setup_device_key_row, peerDeviceKeyId.take(16))
                },
                online = peerDeviceKeyId.isNotBlank() && peerOnline,
                settingsOpen = showSettings,
                searchOpen = searchOpen,
                onBack = { if (showSettings) showSettings = false else onBack() },
                onSearch = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
                onToggleSettings = { showSettings = !showSettings },
                onOpenVerification = { if (!isGroup && peerDeviceKeyId.isNotBlank()) showVerification = true },
            )
        },
        bottomBar = {
            if (!showSettings) {
                Column {
                    if (isRecording) {
                        RecordingBar(
                            seconds = recordSeconds,
                            onStop = { send -> stopVoiceRecording(send) },
                        )
                    }
                    replyTarget?.let { target ->
                        ReplyPreviewBar(
                            name = target.second,
                            excerpt = replyExcerpt(target.first),
                            onClose = { replyTarget = null },
                        )
                    }
                    ChatComposer(
                        body = body,
                        onBodyChange = { body = it },
                        queuedCount = queuedCount,
                        status = sendStatus,
                        onSend = { sendMessage() },
                        onRetry = { retryQueued() },
                        onAttach = { showAttachMenu = true },
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (showSettings) {
            PeerSettingsScreen(
                modifier = Modifier.padding(innerPadding),
                radioStatus = radioStatus,
                onStartBluetooth = { startBluetooth() },
                onStartWifiDirect = { startWifiDirect() },
                onStartLan = { startLan() },
                onStartP2p = { startP2p() },
                onStartRelay = { startRelayRadio() },
                families = families.map { it.id to it.name },
                familySpaceId = familySpaceId,
                onSelectFamily = { familySpaceId = it },
                leaveName = leaveName,
                onLeaveNameChange = { leaveName = it },
                onLeave = {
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
                },
                devices = devices.map { it.deviceKeyId to shortKey(it.deviceKeyId) },
                peerDeviceKeyId = peerDeviceKeyId,
                onSelectPeer = { peerDeviceKeyId = it; showSettings = false },
                onlinePeers = onlinePeers,
                onRemoveDevice = { deviceKeyId ->
                    if (peerDeviceKeyId.isBlank() || peerDeviceKeyId != deviceKeyId) {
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
                                    targetDeviceKeyId = deviceKeyId,
                                )
                            ) {
                                DeviceRemovalResult.Removed -> {
                                    // The device is gone; announce this installation's new key.
                                    runtime.rotateAndBroadcast(familySpaceId, System.currentTimeMillis())
                                    val radio = transport
                                    if (radio == null) {
                                        context.getString(R.string.chat_removed)
                                    } else {
                                        when (
                                            val propagation = propagationService.propagate(
                                                familySpaceId = familySpaceId,
                                                removedDeviceKeyId = deviceKeyId,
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
                },
                ownBindingText = ownBindingText,
                onShowOwnKey = {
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
                },
                onCopyOwnKey = {
                    clipboardManager.setText(AnnotatedString(ownBindingText))
                    keyStatus = context.getString(R.string.chat_key_copied)
                },
                importedBindingText = importedBindingText,
                onImportedBindingChange = { importedBindingText = it },
                onAcceptPeerKey = {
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
                                AgreementKeyAcceptanceResult.AlreadyCurrent ->
                                    context.getString(R.string.chat_peer_key_current)
                                AgreementKeyAcceptanceResult.Conflict ->
                                    context.getString(R.string.chat_peer_key_conflict)
                                AgreementKeyAcceptanceResult.AuthenticationFailed ->
                                    context.getString(R.string.chat_peer_key_auth_failed)
                                AgreementKeyAcceptanceResult.Rejected ->
                                    context.getString(R.string.chat_peer_key_rejected)
                            }
                        }
                    }
                },
                keyStatus = keyStatus,
                receivedCount = receivedCount,
                onRotateKeys = {
                    scope.launch {
                        val delivered = runtime.rotateAndBroadcast(
                            familySpaceId = familySpaceId,
                            nowEpochMillis = System.currentTimeMillis(),
                        )
                        keyStatus = when {
                            delivered > 0 ->
                                context.getString(R.string.chat_rotate_done, delivered)
                            delivered == 0 ->
                                context.getString(R.string.chat_rotate_no_peer)
                            else ->
                                context.getString(R.string.chat_rotate_failed)
                        }
                    }
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .background(colors.wallpaperStart),
            ) {
                if (searchOpen) {
                    ChatSearchRow(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        matchCount = if (searchQuery.isBlank()) null else visibleMessages.size,
                        onClose = {
                            searchOpen = false
                            searchQuery = ""
                        },
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                if (familySpaceId.isBlank() || (!isGroup && peerDeviceKeyId.isBlank())) {
                    ChatEmptyState()
                } else if (chatItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.chat_no_messages),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 10.dp,
                            vertical = 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(chatItems, key = { it.key }) { item ->
                            when (item) {
                                is ChatItem.Day -> DayChip(item.label)
                                is ChatItem.Bubble -> ChatBubble(
                                    message = item.message,
                                    sender = item.sender,
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(item.message.body))
                                    },
                                    onLongPress = {
                                        messageActions = item.message
                                        messageActionsSender = item.sender
                                    },
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }

    val pendingDelete = messageToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { messageToDelete = null },
            title = { Text(stringResource(R.string.chat_delete_title)) },
            text = { Text(stringResource(R.string.chat_delete_hint)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        messageToDelete = null
                        scope.launch { messageDeletion.deleteMessage(pendingDelete.id) }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { messageToDelete = null }) {
                    Text(stringResource(R.string.chat_cancel))
                }
            },
        )
    }
    val pendingActions = messageActions
    if (pendingActions != null) {
        AlertDialog(
            onDismissRequest = { messageActions = null },
            title = { Text(stringResource(R.string.chat_message_actions)) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            val label = if (pendingActions.outgoing) {
                                context.getString(R.string.chats_you)
                            } else {
                                messageActionsSender
                                    ?: context.getString(R.string.chat_member_unknown)
                            }
                            replyTarget = pendingActions to label
                            messageActions = null
                        },
                    ) { Text(stringResource(R.string.chat_reply)) }
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(pendingActions.body))
                            messageActions = null
                        },
                    ) { Text(stringResource(R.string.chat_copy_message)) }
                    TextButton(
                        onClick = {
                            messageToDelete = pendingActions
                            messageActions = null
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { messageActions = null }) {
                    Text(stringResource(R.string.chat_cancel))
                }
            },
        )
    }
}

/** One line of the chat: a day label or a message. */
private sealed interface ChatItem {
    val key: String

    data class Day(val label: String) : ChatItem {
        override val key: String get() = "day-$label"
    }

    data class Bubble(val message: ChatMessage, val sender: String?) : ChatItem {
        override val key: String get() = "message-${message.id}"
    }
}

private fun buildChatItems(
    context: android.content.Context,
    messages: List<ChatMessage>,
    senderNames: Map<String, String>,
): List<ChatItem> {
    if (messages.isEmpty()) return emptyList()
    val todayStart = startOfToday()
    val result = mutableListOf<ChatItem>()
    var currentDay: Long? = null
    messages.sortedWith(compareBy({ it.sentAtEpochMillis }, { it.id })).forEach { message ->
        val day = startOfDay(message.sentAtEpochMillis)
        if (day != currentDay) {
            currentDay = day
            result += ChatItem.Day(dayLabel(context, day, todayStart))
        }
        val sender = if (!message.outgoing && senderNames.isNotEmpty()) {
            senderNames[message.senderDeviceKeyId]
        } else {
            null
        }
        result += ChatItem.Bubble(message, sender)
    }
    return result.asReversed()
}

private fun startOfDay(epochMillis: Long): Long =
    java.util.Calendar.getInstance().run {
        timeInMillis = epochMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
        timeInMillis
    }

private fun startOfToday(): Long = startOfDay(System.currentTimeMillis())

private fun dayLabel(context: android.content.Context, dayStartMillis: Long, todayStartMillis: Long): String =
    when (dayStartMillis) {
        todayStartMillis -> context.getString(R.string.chat_today)
        todayStartMillis - DAY_MILLIS -> context.getString(R.string.chat_yesterday)
        else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            .format(java.util.Date(dayStartMillis))
    }

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

@Composable
private fun ChatTopBar(
    title: String,
    subtitle: String,
    peerKey: String,
    online: Boolean,
    settingsOpen: Boolean,
    searchOpen: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onToggleSettings: () -> Unit,
    onOpenVerification: () -> Unit,
) {
    val searchLabel = stringResource(
        if (searchOpen) R.string.chat_search_close else R.string.chat_search
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .neuRaised(shape = MaterialTheme.shapes.large, elevation = 6.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = MeshIcons.Back,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Avatar(text = title.take(1))
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenVerification),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (online) chatColors.online else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (peerKey.isNotEmpty()) {
                    Text(
                        text = peerKey,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = searchLabel }
                    .clickable(onClick = onSearch),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (searchOpen) MeshIcons.Close else MeshIcons.Search,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleSettings),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (settingsOpen) MeshIcons.Close else MeshIcons.Menu,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeerVerificationSheet(
    name: String,
    deviceKey: String,
    myKeyText: String,
    radioStatus: String,
    onStartBluetooth: () -> Unit,
    onStartLan: () -> Unit,
    onStartP2p: () -> Unit,
    onStartRelay: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.setup_device_key_row, deviceKey.take(16)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.chat_verify_sheet_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // The radio is an everyday action, so it sits on the sheet's
            // surface instead of behind the settings gear.
            Text(
                text = stringResource(R.string.chat_radio_section),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = radioStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NeuButton(
                onClick = onStartBluetooth,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.chat_enable_bt)) }
            OutlinedButton(
                onClick = onStartLan,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.chat_enable_lan)) }
            OutlinedButton(
                onClick = onStartP2p,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.chat_enable_p2p)) }
            OutlinedButton(
                onClick = onStartRelay,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.chat_enable_relay)) }
            if (myKeyText.isNotBlank()) {
                Text(
                    stringResource(R.string.chat_my_key_section),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    myKeyText.take(32) + "…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NeuSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenSettings),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = stringResource(R.string.chat_settings_title),
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun Avatar(text: String, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(AvatarShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun DayChip(label: String) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = chatColors.dateChip) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = chatColors.onDateChip,
            )
        }
    }
}

/** One message as a Telegram-style bubble, with its time and delivery mark. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(
    message: ChatMessage,
    sender: String?,
    onCopy: () -> Unit,
    onLongPress: () -> Unit,
) {
    val colors = chatColors
    val time = remember(message.sentAtEpochMillis) {
        java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
            .format(java.util.Date(message.sentAtEpochMillis))
    }
    val attachment = message.attachment
    val deliveryLabel = stringResource(
        when (message.deliveryState) {
            MessageDeliveryState.QUEUED -> R.string.delivery_queued
            MessageDeliveryState.SENT -> R.string.delivery_sent
            MessageDeliveryState.DELIVERED -> R.string.delivery_delivered
            MessageDeliveryState.READ -> R.string.delivery_read
            MessageDeliveryState.FAILED -> R.string.delivery_failed
        }
    )
    val baseModifier = Modifier.widthIn(max = 330.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        NeuSurface(
            color = if (message.outgoing) colors.bubbleOutgoing else colors.bubbleIncoming,
            shape = if (message.outgoing) BubbleShapeOutgoing else BubbleShapeIncoming,
            elevation = 3.dp,
            modifier = baseModifier.combinedClickable(
                onClick = { if (attachment == null) onCopy() },
                onLongClick = onLongPress,
            ),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                if (sender != null && !message.outgoing) {
                    Text(
                        text = sender,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.bubbleTextSecondary,
                    )
                }
                if (attachment == null) {
                    val reply = ReplyQuoteCodec.split(message.body)
                    if (reply != null) {
                        ReplyQuoteCard(reply.first)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = reply.second,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onBubble,
                        )
                    } else {
                        Text(
                            text = message.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onBubble,
                        )
                    }
                } else {
                    AttachmentContent(attachment = attachment, body = message.body)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.bubbleTextSecondary,
                    )
                    if (message.outgoing) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (message.deliveryState) {
                                MessageDeliveryState.QUEUED -> MeshIcons.Clock
                                MessageDeliveryState.SENT -> MeshIcons.Check
                                MessageDeliveryState.DELIVERED -> MeshIcons.Checks
                                MessageDeliveryState.READ -> MeshIcons.Checks
                                MessageDeliveryState.FAILED -> MeshIcons.Fail
                            },
                            fontFamily = FontAwesomeSolid,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (message.deliveryState) {
                                MessageDeliveryState.DELIVERED -> colors.checkDelivered
                                MessageDeliveryState.READ -> colors.checkDelivered
                                MessageDeliveryState.FAILED -> MaterialTheme.colorScheme.error
                                else -> colors.bubbleTextSecondary
                            },
                            modifier = Modifier.semantics { contentDescription = deliveryLabel },
                        )
                    }
                }
            }
        }
    }
}

/** The quoted message inside a reply bubble: the name is display text. */
@Composable
private fun ReplyQuoteCard(quote: ReplyQuoteCodec.Quote) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(chatColors.bubbleTextSecondary.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 30.dp)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = quote.senderName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = quote.excerpt,
                style = MaterialTheme.typography.labelSmall,
                color = chatColors.bubbleTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The bar above the composer that shows what the next message answers. */
@Composable
private fun ReplyPreviewBar(name: String, excerpt: String, onClose: () -> Unit) {
    NeuSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        shape = MaterialTheme.shapes.medium,
        elevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.chat_reply),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = MeshIcons.Close,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Renders one attachment inside its bubble: an image, a named file, or a voice note. */
@Composable
private fun AttachmentContent(attachment: MessageAttachment, body: String) {    when (attachment.kind) {
        MessageAttachmentKind.IMAGE -> {
            val bitmap = remember(body) {
                val bytes = AttachmentCodec.decode(body)?.content
                bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = attachment.fileName,
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            } else {
                Text(
                    text = stringResource(R.string.chat_image_unreadable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        MessageAttachmentKind.FILE -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = MeshIcons.File,
                    fontFamily = FontAwesomeSolid,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = attachment.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.chat_file),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        MessageAttachmentKind.VOICE -> VoiceRow(body)
    }
}

/** The radio line after a start attempt: which radio runs, or why it did not. */
private fun radioStatusFor(
    context: Context,
    started: Boolean,
    active: MeshRadio?,
    requested: MeshRadio,
    transport: MeshTransport?,
    onText: Int,
): String = when {
    started -> context.getString(onText)
    active != null && active != requested ->
        context.getString(
            R.string.chat_radio_already_active,
            context.getString(
                when (active) {
                    MeshRadio.WIFI_DIRECT -> R.string.radio_label_wifi
                    MeshRadio.LAN_TCP -> R.string.radio_label_lan
                    MeshRadio.P2P -> R.string.radio_label_p2p
                    MeshRadio.INTERNET_RELAY -> R.string.radio_label_relay
                    else -> R.string.radio_label_bt
                },
            ),
        )
    transport == null -> context.getString(R.string.chat_radio_no_identity)
    else -> context.getString(R.string.chat_radio_failed)
}

/** The key-status line for a removal notice the loop handled. */
private fun removalStatus(context: Context, result: RemovalNoticeAcceptanceResult?): String =
    when (result) {
        null -> context.getString(R.string.chat_notice_invalid)
        is RemovalNoticeAcceptanceResult.Removed -> context.getString(R.string.chat_notice_removed)
        is RemovalNoticeAcceptanceResult.AlreadyRemoved ->
            context.getString(R.string.chat_notice_already_removed)
        RemovalNoticeAcceptanceResult.UnknownFamily ->
            context.getString(R.string.chat_notice_unknown_family)
        RemovalNoticeAcceptanceResult.InvalidNotice ->
            context.getString(R.string.chat_notice_signature_invalid)
        RemovalNoticeAcceptanceResult.SignerIsNotThePinnedOwner ->
            context.getString(R.string.chat_notice_signer_not_owner)
        RemovalNoticeAcceptanceResult.NoticeExpired -> context.getString(R.string.chat_notice_expired)
        RemovalNoticeAcceptanceResult.Refused -> context.getString(R.string.chat_notice_refused)
        RemovalNoticeAcceptanceResult.Unavailable -> context.getString(R.string.chat_notice_unavailable)
    }

/** Plays a received voice note from its sealed body through a temp file. */
@Composable
private fun VoiceRow(body: String) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            player?.release()
            player = null
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    val current = player
                    if (current != null) {
                        runCatching { current.stop() }
                        current.release()
                        player = null
                        playing = false
                    } else {
                        val bytes = AttachmentCodec.decode(body)?.content
                        if (bytes == null) {
                            playing = false
                        } else {
                            val file = File(context.cacheDir, "voice-${UUID.randomUUID()}.amr")
                            try {
                                file.writeBytes(bytes)
                                val media = MediaPlayer()
                                media.setDataSource(file.path)
                                media.setOnCompletionListener {
                                    it.release()
                                    runCatching { file.delete() }
                                    player = null
                                    playing = false
                                }
                                media.prepare()
                                media.start()
                                player = media
                                playing = true
                            } catch (_: Exception) {
                                runCatching { file.delete() }
                                playing = false
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (playing) MeshIcons.Pause else MeshIcons.Play,
                fontFamily = FontAwesomeSolid,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.chat_voice),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The bar shown while a voice note is being recorded. */
@Composable
private fun RecordingBar(seconds: Int, onStop: (send: Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.chat_recording) + " " + seconds / 60 + ":" +
                (seconds % 60).toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onStop(false) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Close,
                fontFamily = FontAwesomeSolid,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onStop(true) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Send,
                fontFamily = FontAwesomeSolid,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ChatComposer(
    body: String,
    onBodyChange: (String) -> Unit,
    queuedCount: Int,
    status: String?,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onAttach: () -> Unit,
) {
    val colors = chatColors
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Column {
            if (queuedCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.chat_queued, queuedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.chat_retry_send),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            status?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(horizontal = 14.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                NeuIconSurface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAttach),
                    shape = CircleShape,
                    elevation = 4.dp,
                ) {
                    Text(
                        text = MeshIcons.Paperclip,
                        fontFamily = FontAwesomeSolid,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = onBodyChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_message_label),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    shape = ComposerShape,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.composer,
                        unfocusedContainerColor = colors.composer,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                NeuIconSurface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = body.isNotBlank(), onClick = onSend),
                    shape = CircleShape,
                    elevation = 5.dp,
                    color = if (body.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                    Text(
                        text = MeshIcons.Send,
                        fontFamily = FontAwesomeSolid,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Chats,
                fontFamily = FontAwesomeSolid,
                fontSize = 30.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.chat_no_conversation),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.chat_choose_peer_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PeerSettingsScreen(
    modifier: Modifier = Modifier,
    radioStatus: String,
    onStartBluetooth: () -> Unit,
    onStartWifiDirect: () -> Unit,
    onStartLan: () -> Unit,
    onStartP2p: () -> Unit,
    onStartRelay: () -> Unit,
    families: List<Pair<String, String>>,
    familySpaceId: String,
    onSelectFamily: (String) -> Unit,
    leaveName: String,
    onLeaveNameChange: (String) -> Unit,
    onLeave: () -> Unit,
    devices: List<Pair<String, String>>,
    peerDeviceKeyId: String,
    onSelectPeer: (String) -> Unit,
    onlinePeers: Set<String>,
    onRemoveDevice: (String) -> Unit,
    ownBindingText: String,
    onShowOwnKey: () -> Unit,
    onCopyOwnKey: () -> Unit,
    importedBindingText: String,
    onImportedBindingChange: (String) -> Unit,
    onAcceptPeerKey: () -> Unit,
    onRotateKeys: () -> Unit,
    keyStatus: String?,
    receivedCount: Int,
) {
    var showAdvanced by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.chat_settings_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            text = stringResource(R.string.chat_settings_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        SettingsCard(title = stringResource(R.string.chat_radio_section)) {
            Text(
                text = radioStatus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuButton(onClick = onStartBluetooth, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.chat_enable_bt))
                }
                OutlinedButton(onClick = onStartWifiDirect, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.chat_enable_wifi))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onStartLan, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.chat_enable_lan))
                }
                OutlinedButton(onClick = onStartP2p, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.chat_enable_p2p))
                }
            }
            OutlinedButton(onClick = onStartRelay, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.chat_enable_relay))
            }
            Text(
                text = stringResource(R.string.chat_lan_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.chat_p2p_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.chat_relay_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.chat_radio_one_path),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(title = stringResource(R.string.chat_family)) {
            if (families.isEmpty()) {
                Text(
                    text = stringResource(R.string.chat_create_family_first),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            families.forEach { (id, name) ->
                ChoiceRow(
                    text = name,
                    selected = id == familySpaceId,
                    onClick = { onSelectFamily(id) },
                )
            }
        }

        SettingsCard(
            title = stringResource(R.string.chat_devices),
            subtitle = if (peerDeviceKeyId.isBlank()) {
                stringResource(R.string.chat_select_peer_first)
            } else if (peerDeviceKeyId in onlinePeers) {
                stringResource(R.string.chat_peer_online)
            } else {
                stringResource(R.string.chat_peer_offline)
            },
        ) {
            if (devices.isEmpty()) {
                Text(
                    text = stringResource(R.string.chat_no_devices),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            devices.forEach { (id, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ChoiceRow(
                            text = label,
                            selected = id == peerDeviceKeyId,
                            onClick = { onSelectPeer(id) },
                        )
                        Text(
                            text = if (id in onlinePeers) {
                                stringResource(R.string.chat_peer_online)
                            } else {
                                stringResource(R.string.chat_peer_offline)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (id in onlinePeers) {
                                chatColors.online
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    TextButton(onClick = { onRemoveDevice(id) }) {
                        Text(
                            text = stringResource(R.string.chat_remove_device),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        TextButton(
            onClick = { showAdvanced = !showAdvanced },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    if (showAdvanced) R.string.chat_advanced_hide else R.string.chat_advanced_show
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        if (showAdvanced) {
        SettingsCard(
            title = stringResource(R.string.chat_my_key_section),
            subtitle = stringResource(R.string.chat_key_created_hint),
        ) {
            OutlinedButton(onClick = onShowOwnKey, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.chat_show_my_key))
            }
            if (ownBindingText.isNotEmpty()) {
                Text(
                    text = ownBindingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onCopyOwnKey, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.chat_copy_key))
                }
            }
        }

        SettingsCard(
            title = stringResource(R.string.chat_peer_key_section),
            subtitle = stringResource(R.string.chat_peer_key_hint),
        ) {
            OutlinedTextField(
                value = importedBindingText,
                onValueChange = onImportedBindingChange,
                label = { Text(stringResource(R.string.chat_peer_key)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )
            OutlinedButton(onClick = onAcceptPeerKey, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.chat_verify_peer_key))
            }
        }

        SettingsCard(title = stringResource(R.string.chat_leave_section)) {
            OutlinedTextField(
                value = leaveName,
                onValueChange = onLeaveNameChange,
                label = { Text(stringResource(R.string.chat_leave_confirm)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedButton(onClick = onLeave, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.chat_leave),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = stringResource(R.string.chat_leave_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(
            title = stringResource(R.string.chat_rotate_section),
            subtitle = stringResource(R.string.chat_rotate_note),
        ) {
            OutlinedButton(onClick = onRotateKeys, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.chat_rotate_button))
            }
        }
        }

        SettingsCard(title = stringResource(R.string.chat_privacy_title)) {
            Text(
                text = stringResource(R.string.chat_received_session, receivedCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.chat_claim_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        keyStatus?.let {
            Text(
                text = it,
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    NeuSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content()
        }
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Text(
                    text = MeshIcons.Check,
                    fontFamily = FontAwesomeSolid,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun shortKey(value: String): String =
    if (value.length <= 12) value else value.take(12) + "…"

/** The outcome of reading one attachment off the storage provider. */
private sealed interface AttachmentRead {
    data class Content(val bytes: ByteArray) : AttachmentRead
    data object TooLarge : AttachmentRead
    data object Unavailable : AttachmentRead
}

private const val MAX_IMAGE_EDGE = 1024

/** AMR-NB at 12.2 kbps is about 1.5 KiB/s, so this keeps a note under the cap. */
private const val MAX_VOICE_SECONDS = 30

private fun startRecorder(context: Context, file: File): MediaRecorder =
    MediaRecorder().apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.AMR_NB)
        setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
        setAudioEncodingBitRate(12200)
        setAudioSamplingRate(8000)
        setOutputFile(file.absolutePath)
        prepare()
        start()
    }

private fun readAttachment(context: Context, uri: Uri, kind: MessageAttachmentKind): AttachmentRead =
    when (kind) {
        MessageAttachmentKind.IMAGE -> readScaledImageBytes(context, uri)
        MessageAttachmentKind.FILE -> readUriBytes(context, uri)
        MessageAttachmentKind.VOICE -> AttachmentRead.Unavailable
    }

/** Reads any file, refusing anything above the attachment bound early. */
private fun readUriBytes(context: Context, uri: Uri): AttachmentRead {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var read: Int
            while (input.read(chunk).also { read = it } != -1) {
                buffer.write(chunk, 0, read)
                if (buffer.size() > AttachmentCodec.MAX_CONTENT_BYTES) {
                    return AttachmentRead.TooLarge
                }
            }
            AttachmentRead.Content(buffer.toByteArray())
        } ?: AttachmentRead.Unavailable
    } catch (_: Exception) {
        AttachmentRead.Unavailable
    }
}

/**
 * Reads one image small enough to ride the envelope: a long edge at most
 * [MAX_IMAGE_EDGE] and a JPEG whose bytes fit the attachment bound.
 */
private fun readScaledImageBytes(context: Context, uri: Uri): AttachmentRead {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return AttachmentRead.Unavailable
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return AttachmentRead.Unavailable
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_IMAGE_EDGE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        } ?: return AttachmentRead.Unavailable
        var quality = 80
        while (quality >= 30) {
            val bytes = ByteArrayOutputStream().also { buffer ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, buffer)
            }.toByteArray()
            if (bytes.size <= AttachmentCodec.MAX_CONTENT_BYTES) return AttachmentRead.Content(bytes)
            quality -= 15
        }
        AttachmentRead.TooLarge
    } catch (_: Exception) {
        AttachmentRead.Unavailable
    }
}


/** The messages a search query keeps: the body, or the name of an attachment. */
private fun messagesMatching(messages: List<ChatMessage>, query: String): List<ChatMessage> {
    val needle = query.trim()
    if (needle.isEmpty()) return messages
    return messages.filter { message ->
        val attachment = message.attachment
        if (attachment != null) {
            attachment.fileName.contains(needle, ignoreCase = true)
        } else {
            message.body.contains(needle, ignoreCase = true)
        }
    }
}

/** The search field and its match count, shown under the chat's header. */
@Composable
private fun ChatSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    matchCount: Int?,
    onClose: () -> Unit,
) {
    val closeLabel = stringResource(R.string.chat_search_close)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .neuRaised(shape = MaterialTheme.shapes.large, elevation = 4.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.chat_search_placeholder)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        if (matchCount != null) {
            Text(
                text = if (matchCount == 0) {
                    stringResource(R.string.chat_search_empty)
                } else {
                    stringResource(R.string.chat_search_count, matchCount)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .semantics { contentDescription = closeLabel }
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = MeshIcons.Close,
                fontFamily = FontAwesomeSolid,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
