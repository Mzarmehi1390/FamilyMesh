package com.familymesh.app.ui.messaging

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    var radioStatus by remember { mutableStateOf("بلوتوث فعال نیست.") }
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
                started != null -> "بلوتوث فعال است؛ دستگاه‌های خانواده را جست‌وجو می‌کند."
                runtime.activeRadio() != null ->
                    "یک مسیر بی‌سیم از قبل فعال است (${runtime.activeRadio()?.name})؛ برای تغییر، برنامه را ببند و باز کن."
                else -> "ابتدا در صفحه اصلی هویت دستگاه را بساز."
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
                started != null -> "وای‌فای دایرکت فعال است؛ دستگاه‌های خانواده را جست‌وجو می‌کند."
                runtime.activeRadio() != null ->
                    "یک مسیر بی‌سیم از قبل فعال است (${runtime.activeRadio()?.name})؛ برای تغییر، برنامه را ببند و باز کن."
                else -> "ابتدا در صفحه اصلی هویت دستگاه را بساز."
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
                text = "گفت‌وگوی خانواده",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(onClick = onBack) { Text("بازگشت") }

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
            ) { Text("فعال‌سازی بلوتوث") }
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
            ) { Text("فعال‌سازی وای‌فای دایرکت") }
            Text(
                text = "هر بار فقط یک مسیر بی‌سیم اجرا می‌شود؛ پس از انتخاب، تا راه‌اندازی دوباره همان مسیر می‌ماند.",
                style = MaterialTheme.typography.bodySmall,
            )

            Text("خانواده", fontWeight = FontWeight.SemiBold)
            if (families.isEmpty()) {
                Text("ابتدا در صفحه اصلی یک خانواده بساز.")
            }
            families.forEach { family ->
                OutlinedButton(onClick = { familySpaceId = family.id }) {
                    Text(
                        if (family.id == familySpaceId) "✓ ${family.name}" else family.name
                    )
                }
            }

            Text("خروج از این خانواده", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = leaveName,
                onValueChange = { leaveName = it },
                label = { Text("نام خانواده را برای تأیید بنویس") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    if (familySpaceId.isBlank()) {
                        keyStatus = "ابتدا خانواده را انتخاب کن."
                    } else {
                        scope.launch {
                            keyStatus = when (
                                val result = leaveService.leave(familySpaceId, leaveName)
                            ) {
                                is FamilyLeaveResult.Left ->
                                    if (result.fullyCleanedUp) {
                                        "از این خانواده خارج شدی؛ رکوردهای محلی پاک شد."
                                    } else {
                                        "از خانواده خارج شدی؛ بخشی از رکوردهای محلی پاک نشد."
                                    }
                                FamilyLeaveResult.UnknownFamily ->
                                    "این خانواده روی این دستگاه نیست."
                                FamilyLeaveResult.ConfirmationMismatch ->
                                    "نام واردشده با نام خانواده یکی نیست."
                                FamilyLeaveResult.Unavailable ->
                                    "خروج انجام نشد."
                            }
                        }
                    }
                }
            ) { Text("خروج از خانواده") }
            Text(
                text = "خروج فقط روی همین دستگاه است. دستگاه‌های دیگر خبردار نمی‌شوند؛ " +
                    "اعلام حذف فقط از مالک اولیه می‌رسد.",
                style = MaterialTheme.typography.bodySmall,
            )

            Text("کلید توافق من", fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            val identity = deviceKeyManager.getPublicIdentity()
                            if (identity == null) {
                                keyStatus = "هویت دستگاه وجود ندارد."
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
                            keyStatus = "کلید توافق ساخته شد؛ متن زیر را به همتا بده."
                        } catch (_: Exception) {
                            keyStatus = "ساخت کلید توافق ناموفق بود."
                        }
                    }
                }
            ) { Text("ساخت یا نمایش کلید من") }
            if (ownBindingText.isNotEmpty()) {
                Text(ownBindingText, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(ownBindingText))
                        keyStatus = "متن کلید کپی شد."
                    }
                ) { Text("کپی متن کلید") }
            }
            keyStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            Text("دستگاه‌های تأییدشده", fontWeight = FontWeight.SemiBold)
            if (peerDeviceKeyId.isNotEmpty()) {
                val peerOnline = peerDeviceKeyId in onlinePeers
                val queuedForPeer = messages.count {
                    it.outgoing && it.deliveryState == MessageDeliveryState.QUEUED
                }
                Text(
                    text = when {
                        peerOnline -> "همتا آنلاین است."
                        queuedForPeer > 0 -> "همتا آفلاین است؛ $queuedForPeer پیام در صف می‌ماند."
                        else -> "همتا آفلاین است؛ پیام‌های تازه در صف می‌مانند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (devices.isEmpty()) {
                Text("برای این خانواده دستگاه تأییدشده‌ای ثبت نشده است.")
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
                            keyStatus = "ابتدا همین دستگاه را انتخاب کن."
                        } else {
                            scope.launch {
                                val identity = deviceKeyManager.getPublicIdentity()
                                if (identity == null) {
                                    keyStatus = "هویت دستگاه وجود ندارد."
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
                                            "دستگاه از این نصب حذف شد؛ برای اعلام به بقیه، بلوتوث را فعال کن."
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
                                                    "دستگاه حذف شد؛ اعلام برای $sent دستگاه ارسال شد."
                                                }
                                                RemovalPropagationResult.NoRecipients ->
                                                    "دستگاه حذف شد؛ دستگاه دیگری برای اعلام نیست."
                                                RemovalPropagationResult.NotTheOwner ->
                                                    "دستگاه حذف شد؛ فقط مالک اولیه می‌تواند به بقیه اعلام کند."
                                                RemovalPropagationResult.NoDeviceIdentity ->
                                                    "دستگاه حذف شد؛ هویت دستگاه وجود ندارد."
                                                RemovalPropagationResult.InvalidRequest,
                                                RemovalPropagationResult.Unavailable,
                                                -> "دستگاه حذف شد؛ اعلام به بقیه انجام نشد."
                                            }
                                        }
                                    }
                                    DeviceRemovalResult.NotAuthorized ->
                                        "اجازه‌ی حذف این دستگاه را نداری."
                                    DeviceRemovalResult.TargetIsOwner ->
                                        "مالک اولیه از این راه حذف نمی‌شود."
                                    DeviceRemovalResult.TargetNotFound ->
                                        "دستگاه پیدا نشد."
                                    DeviceRemovalResult.SelfRemovalRefused ->
                                        "حذف دستگاه خودت از این راه ممکن نیست."
                                }
                            }
                        }
                    }
                ) { Text("حذف دستگاه") }
            }

            OutlinedTextField(
                value = importedBindingText,
                onValueChange = { importedBindingText = it },
                label = { Text("کلید توافق همتا (FMAB1.)") },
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
                        keyStatus = "ابتدا دستگاه همتا را انتخاب کن."
                    } else if (binding == null) {
                        keyStatus = "متن کلید معتبر نیست."
                    } else {
                        scope.launch {
                            val signingKey = try {
                                Base64.getDecoder().decode(device.publicKeyBase64)
                            } catch (_: Exception) {
                                null
                            }
                            if (signingKey == null) {
                                keyStatus = "کلید امضای همتا معتبر نیست."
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
                                    "کلید توافق همتا ذخیره شد."
                                AgreementKeyAcceptanceResult.Conflict ->
                                    "کلید دیگری برای این دستگاه ذخیره شده است."
                                AgreementKeyAcceptanceResult.AuthenticationFailed ->
                                    "امضای کلید تأیید نشد."
                                AgreementKeyAcceptanceResult.Rejected ->
                                    "کلید توافق پذیرفته نشد."
                            }
                        }
                    }
                }
            ) { Text("بررسی و ذخیره کلید همتا") }

            Text("پیام‌ها", fontWeight = FontWeight.SemiBold)
            if (messages.isEmpty()) {
                Text("هنوز پیامی نیست.")
            }
            messages.forEach { message -> MessageRow(message) }

            val queuedCount = messages.count {
                it.outgoing && it.deliveryState == MessageDeliveryState.QUEUED
            }
            if (queuedCount > 0) {
                Text(
                    text = "$queuedCount پیام در صف ارسال است.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = {
                        if (familySpaceId.isBlank() || peerDeviceKeyId.isBlank()) {
                            sendStatus = "خانواده و دستگاه همتا را انتخاب کن."
                        } else {
                            scope.launch {
                                val delivery = runtime.deliveryService()
                                if (delivery == null) {
                                    sendStatus = "مسیر ارسال آماده نیست."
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
                                        "${result.sent} پیام ارسال شد؛ ${result.remaining} در صف ماند."
                                    MessageDeliveryResult.MissingPeerKey ->
                                        "کلید توافق همتا ذخیره نشده است."
                                }
                            }
                        }
                    }
                ) { Text("تلاش دوباره برای ارسال") }
            }

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("پیام") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val currentTransport = transport
                    val peerKeyId = peerDeviceKeyId
                    val family = familySpaceId
                    val text = body
                    if (currentTransport == null) {
                        sendStatus = "بلوتوث فعال نیست."
                    } else if (family.isBlank() || peerKeyId.isBlank()) {
                        sendStatus = "خانواده و دستگاه همتا را انتخاب کن."
                    } else if (text.isBlank()) {
                        sendStatus = "متن پیام خالی است."
                    } else {
                        scope.launch {
                            val peerAgreementKey = agreementKeys.findAgreementKey(family, peerKeyId)
                            if (peerAgreementKey == null) {
                                sendStatus = "کلید توافق همتا ذخیره نشده است."
                                return@launch
                            }
                            val service = runtime.sendService()
                            if (service == null) {
                                sendStatus = "مسیر ارسال آماده نیست."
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
                                    "ارسال شد."
                                }
                                is OutgoingMessageResult.Queued -> {
                                    body = ""
                                    "در صف ماند؛ همتا در دسترس نیست."
                                }
                                is OutgoingMessageResult.Failed -> "ارسال ناموفق بود."
                                OutgoingMessageResult.InvalidRequest -> "درخواست نامعتبر است."
                                OutgoingMessageResult.NoDeviceIdentity -> "هویت دستگاه وجود ندارد."
                                OutgoingMessageResult.KeyUnavailable -> "کلید توافق در دسترس نیست."
                            }
                        }
                    }
                }
            ) { Text("ارسال") }
            sendStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Text(
                text = "پیام‌های دریافتی این نشست: $receivedCount",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun MessageRow(message: ChatMessage) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(message.body)
            Text(
                text = if (message.outgoing) {
                    "ارسال • ${message.deliveryState.name}"
                } else {
                    "دریافت"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun shortKey(value: String): String =
    if (value.length <= 12) value else value.take(12) + "…"
