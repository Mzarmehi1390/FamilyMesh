package com.familymesh.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.familymesh.core.common.domain.DeviceEnrollmentRequest
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.InitialOwnerPinResult
import com.familymesh.core.identity.DeviceEnrollmentProofAcceptanceService
import com.familymesh.core.identity.DeviceEnrollmentProofSigner
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.EnrollmentProofAcceptanceResult
import com.familymesh.core.identity.EnrollmentProofTextCodec
import com.familymesh.core.identity.EnrollmentDecisionSigner
import com.familymesh.core.identity.EnrollmentDecisionOutcome
import com.familymesh.core.identity.EnrollmentDecisionTextCodec
import com.familymesh.core.identity.EnrollmentDecisionAcceptanceService
import com.familymesh.core.identity.EnrollmentDecisionAcceptanceResult
import com.familymesh.core.identity.EnrollmentAcceptanceSigner
import com.familymesh.core.identity.EnrollmentAcceptanceTextCodec
import com.familymesh.core.identity.EnrollmentFinalizationService
import com.familymesh.core.identity.EnrollmentFinalizationOutcome
import com.familymesh.core.identity.OwnerDecisionIssuanceResult
import com.familymesh.core.identity.OwnerDecisionIssuanceService
import com.familymesh.core.identity.OwnerInboxEntry
import com.familymesh.core.identity.OwnerInboxResult
import com.familymesh.core.identity.OwnerInboxService
import com.familymesh.core.identity.InitialOwnerTrustBundleCodec
import com.familymesh.core.identity.InitialOwnerTrustBundle
import java.util.UUID
import java.util.Base64
import androidx.compose.ui.unit.dp
import com.familymesh.core.common.domain.FamilySpace
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.storage.LocalProfileRepository
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceKeyManagerException
import com.familymesh.core.identity.DeviceKeySecurityInfoProvider
import com.familymesh.core.identity.DeviceKeySecurityLevel
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.crypto.SignedInvitationClaimTextCodec
import com.familymesh.core.messaging.InvitationClaimAcceptanceResult
import com.familymesh.core.messaging.InvitationClaimAcceptanceService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun FamilyMeshHomeScreen() {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val profileRepository: LocalProfileRepository = koinInject()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val keySecurityInfoProvider: DeviceKeySecurityInfoProvider = koinInject()
    val messageSigner: DeviceMessageSigner = koinInject()
    val proofAcceptanceService: DeviceEnrollmentProofAcceptanceService = koinInject()
    val initialOwnerTrustRepository: InitialOwnerTrustRepository = koinInject()
    val initialOwnerPinRepository: InitialOwnerPinRepository = koinInject()
    val decisionAcceptanceService: EnrollmentDecisionAcceptanceService = koinInject()
    val enrollmentFinalizationService: EnrollmentFinalizationService = koinInject()
    val enrollmentFinalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val claimAcceptanceService: InvitationClaimAcceptanceService = koinInject()
    val ownerDecisionIssuanceService: OwnerDecisionIssuanceService = koinInject()
    val ownerInboxService: OwnerInboxService = koinInject()
    var inboxEntries by remember { mutableStateOf<Map<String, OwnerInboxEntry>>(emptyMap()) }
    val clipboardManager = LocalClipboardManager.current
    val profile by profileRepository.profile.collectAsState(initial = null)
    val familySpaces by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    val pendingEnrollmentRequests by proofAcceptanceService.observePendingRequests().collectAsState(initial = emptyList())
    val initialOwners by initialOwnerTrustRepository.observeInitialOwners().collectAsState(initial = emptyList())
    val trustedOwners by initialOwnerPinRepository.observeTrustedOwners().collectAsState(initial = emptyList())

    var inboxRevision by remember { mutableStateOf(0) }

    LaunchedEffect(pendingEnrollmentRequests, inboxRevision) {
        inboxEntries = when (val result = ownerInboxService.entries(pendingEnrollmentRequests)) {
            is OwnerInboxResult.Available -> result.entries.associateBy { it.request.requestId }
            OwnerInboxResult.Unavailable -> emptyMap()
        }
    }
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var familyName by remember { mutableStateOf("") }
    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var identityError by remember { mutableStateOf<String?>(null) }
    var keySecurityLevel by remember { mutableStateOf<DeviceKeySecurityLevel?>(null) }
    var isCreatingIdentity by remember { mutableStateOf(false) }
    var selectedFamilySpaceId by remember { mutableStateOf("") }
    val authenticatedDevices by enrollmentFinalizationRepository.observeAuthenticatedDevices(selectedFamilySpaceId).collectAsState(initial = emptyList())
    var generatedProofText by remember { mutableStateOf("") }
    var importedProofText by remember { mutableStateOf("") }
    var proofStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingProof by remember { mutableStateOf(false) }
    var importedClaimText by remember { mutableStateOf("") }
    var claimStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingClaim by remember { mutableStateOf(false) }
    var bootstrapFamilySpaceId by remember { mutableStateOf<String?>(null) }
    var isEstablishingOwner by remember { mutableStateOf(false) }
    var importedOwnerBundleText by remember { mutableStateOf("") }
    var ownerFingerprintConfirmation by remember { mutableStateOf("") }
    var ownerBundlePreview by remember { mutableStateOf<InitialOwnerTrustBundle?>(null) }
    var ownerBundleStatus by remember { mutableStateOf<String?>(null) }
    var isPinningOwner by remember { mutableStateOf(false) }
    var generatedDecisionText by remember { mutableStateOf("") }
    var importedDecisionText by remember { mutableStateOf("") }
    var decisionStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingDecision by remember { mutableStateOf(false) }
    var importedApprovalForAcceptance by remember { mutableStateOf("") }
    var generatedAcceptanceText by remember { mutableStateOf("") }
    var importedAcceptanceText by remember { mutableStateOf("") }
    var acceptanceStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingAcceptance by remember { mutableStateOf(false) }

    LaunchedEffect(familySpaces) {
        if (selectedFamilySpaceId.isBlank() && familySpaces.isNotEmpty()) {
            selectedFamilySpaceId = familySpaces.first().id
        } else if (familySpaces.none { it.id == selectedFamilySpaceId }) {
            selectedFamilySpaceId = familySpaces.firstOrNull()?.id.orEmpty()
        }
    }

    LaunchedEffect(deviceKeyManager) {
        try {
            deviceIdentity = deviceKeyManager.getPublicIdentity()
            identityError = null
            keySecurityLevel = if (deviceIdentity != null) {
                runCatching { keySecurityInfoProvider.getSecurityLevel() }.getOrNull()
            } else null
        } catch (failure: DeviceKeyManagerException) {
            identityError = when (failure) {
                is DeviceKeyManagerException.KeyInvalidated,
                is DeviceKeyManagerException.KeyMaterialMissing,
                is DeviceKeyManagerException.CorruptKeyMaterial -> "این هویت دستگاه به بازیابی نیاز دارد و به‌صورت خودکار جایگزین نمی‌شود."
                else -> "ذخیره‌سازی هویت دستگاه موقتاً در دسترس نیست."
            }
        } catch (_: Exception) {
            identityError = "هویت امضای این دستگاه خوانده نشد."
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(contentPadding).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            bootstrapFamilySpaceId?.let { familyId ->
                val targetSpace = familySpaces.firstOrNull { it.id == familyId }
                AlertDialog(
                    onDismissRequest = { if (!isEstablishingOwner) bootstrapFamilySpaceId = null },
                    title = { Text("ثبت مالک اولیه؟") },
                    text = {
                        Text(
                            "این کلید امضای همین دستگاه را فقط روی این نصب به‌عنوان مالک اول ${targetSpace?.name ?: "این خانواده"} ثبت می‌کند. مالکیت را به دستگاه‌های دیگر اثبات نمی‌کند."
                        )
                    },
                    confirmButton = {
                        Button(
                            enabled = !isEstablishingOwner && deviceIdentity != null && displayName.isNotBlank(),
                            onClick = {
                                val identity = deviceIdentity ?: return@Button
                                isEstablishingOwner = true
                                coroutineScope.launch {
                                    try {
                                        val established = initialOwnerTrustRepository.establishInitialOwner(
                                            familySpaceId = familyId,
                                            ownerDeviceKeyId = identity.keyId,
                                            displayName = displayName,
                                            establishedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                        )
                                        snackbarHostState.showSnackbar(
                                            if (established) "مالک اولیه روی این دستگاه ثبت شد."
                                            else "برای این خانواده از قبل مالک اولیه ثبت شده است."
                                        )
                                    } catch (_: Exception) {
                                        snackbarHostState.showSnackbar("ثبت مالک اولیه انجام نشد.")
                                    } finally {
                                        isEstablishingOwner = false
                                        bootstrapFamilySpaceId = null
                                    }
                                }
                            }
                        ) { Text(if (isEstablishingOwner) "در حال ذخیره…" else "تأیید مالک اولیه") }
                    },
                    dismissButton = {
                        OutlinedButton(
                            enabled = !isEstablishingOwner,
                            onClick = { bootstrapFamilySpaceId = null }
                        ) { Text("انصراف") }
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FamilyMesh", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("فضایی خصوصی برای خانواده‌ی شما", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("نمایه‌ی این دستگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("نام نمایشی") },
                        singleLine = true,
                        supportingText = { Text("فقط روی همین دستگاه ذخیره می‌شود · حداکثر ۴۰ نویسه") }
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                runCatching { profileRepository.updateDisplayName(displayName) }
                                    .onSuccess { snackbarHostState.showSnackbar("نام نمایشی روی این دستگاه ذخیره شد.") }
                                    .onFailure { snackbarHostState.showSnackbar("ابتدا نام نمایشی را بنویس.") }
                            }
                        },
                        enabled = profile != null && displayName.isNotBlank() && displayName.trim() != profile?.displayName,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ذخیره‌ی نمایه") }
                    Text(
                        text = if (profile == null) "در حال آماده‌سازی نمایه‌ی محلی…" else "شناسه‌ی محلی دستگاه: ${profile!!.deviceId.take(8)}…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("هویت امضای دستگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (deviceIdentity != null) {
                        Text("شناسه‌ی کلید عمومی: ${deviceIdentity!!.keyId.take(16)}…", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "محافظت کلید: " + when (keySecurityLevel) {
                                DeviceKeySecurityLevel.SOFTWARE -> "نرم‌افزاری"
                                DeviceKeySecurityLevel.TRUSTED_ENVIRONMENT -> "محیط امن"
                                DeviceKeySecurityLevel.STRONGBOX -> "StrongBox"
                                DeviceKeySecurityLevel.UNKNOWN, null -> "نامشخص"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "این فقط مالکیت یک کلید دستگاه را اثبات می‌کند و دستگاه را در خانواده ثبت نمی‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            identityError ?: "هنوز هویت امضایی روی این دستگاه ساخته نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                isCreatingIdentity = true
                                coroutineScope.launch {
                                    try {
                                        deviceIdentity = deviceKeyManager.createPublicIdentity()
                                        identityError = null
                                        keySecurityLevel = runCatching {
                                            keySecurityInfoProvider.getSecurityLevel()
                                        }.getOrNull()
                                        snackbarHostState.showSnackbar("هویت امضای دستگاه به‌صورت محلی ساخته شد.")
                                    } catch (failure: DeviceKeyManagerException) {
                                        identityError = when (failure) {
                                            is DeviceKeyManagerException.IdentityAlreadyExists -> "هویت دستگاه از قبل وجود دارد؛ وضعیت برنامه را تازه کن."
                                            is DeviceKeyManagerException.KeyMaterialMissing,
                                            is DeviceKeyManagerException.KeyInvalidated,
                                            is DeviceKeyManagerException.CorruptKeyMaterial -> "هویت دستگاه به بازیابی نیاز دارد و جایگزینی ساخته نشد."
                                            else -> "ساخت هویت امضای دستگاه انجام نشد."
                                        }
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } catch (_: Exception) {
                                        identityError = "ساخت هویت امضای دستگاه انجام نشد."
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } finally {
                                        isCreatingIdentity = false
                                    }
                                }
                            },
                            enabled = !isCreatingIdentity && identityError == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isCreatingIdentity) "در حال ساخت هویت…" else "ساخت هویت امضای دستگاه")
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مدرک ثبت دستگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "یک درخواست کوتاه‌مدت و امضاشده‌ی MEMBER برای یک خانواده روی همین دستگاه بساز و کد را به مدیر خانواده بده.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (familySpaces.isEmpty()) {
                        Text("ابتدا یک خانواده بساز؛ این دستگاه فقط برای خانواده‌ای که اینجا ذخیره شده درخواست می‌سازد.")
                    } else {
                        Text("انتخاب خانواده", style = MaterialTheme.typography.labelLarge)
                        familySpaces.forEach { space ->
                            OutlinedButton(
                                onClick = { selectedFamilySpaceId = space.id; generatedProofText = ""; proofStatus = null },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isProcessingProof
                            ) {
                                Text(if (selectedFamilySpaceId == space.id) "✓ ${space.name}" else space.name)
                            }
                        }
                        Button(
                            onClick = {
                                val identity = deviceIdentity
                                if (identity == null) {
                                    proofStatus = "ابتدا هویت امضای این دستگاه را بساز."
                                } else {
                                    isProcessingProof = true
                                    proofStatus = null
                                    coroutineScope.launch {
                                        try {
                                            val now = System.currentTimeMillis().coerceAtLeast(0L)
                                            val request = DeviceEnrollmentRequest(
                                                id = UUID.randomUUID().toString(),
                                                familySpaceId = selectedFamilySpaceId,
                                                deviceKeyId = identity.keyId,
                                                requestedRole = FamilyRole.MEMBER,
                                                createdAtEpochMillis = now,
                                                expiresAtEpochMillis = now + 15L * 60L * 1000L
                                            )
                                            val proof = DeviceEnrollmentProofSigner(messageSigner).sign(request, identity)
                                            generatedProofText = EnrollmentProofTextCodec.encode(proof, identity)
                                            proofStatus = "درخواست امضاشده ساخته شد؛ تا ۱۵ دقیقه معتبر است."
                                        } catch (_: Exception) {
                                            proofStatus = "ساخت درخواست امضاشده انجام نشد؛ هویت دستگاه را بررسی کن."
                                        } finally {
                                            isProcessingProof = false
                                        }
                                    }
                                }
                            },
                            enabled = deviceIdentity != null && selectedFamilySpaceId.isNotBlank() && !isProcessingProof,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isProcessingProof) "در حال ساخت درخواست…" else "ساخت درخواست امضاشده") }
                    }
                    if (generatedProofText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedProofText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("این کد ثبت دستگاه را بده") },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedProofText))
                                proofStatus = "کد ثبت دستگاه کپی شد."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("کپی کد ثبت دستگاه") }
                    }
                    Text("دریافت درخواست", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedProofText,
                        onValueChange = { importedProofText = it.take(6000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("کد ثبت دستگاه را بچسبان") },
                        minLines = 3,
                        enabled = !isProcessingProof
                    )
                    OutlinedButton(
                        onClick = {
                            isProcessingProof = true
                            proofStatus = null
                            coroutineScope.launch {
                                try {
                                    val decoded = EnrollmentProofTextCodec.decode(importedProofText.trim())
                                    val localFamilyExists = familySpaces.any { it.id == decoded.proof.familySpaceId }
                                    if (!localFamilyExists) {
                                        proofStatus = "این کد به خانواده‌ای اشاره می‌کند که روی این دستگاه ذخیره نشده است."
                                    } else if (decoded.proof.requestedRole != FamilyRole.MEMBER) {
                                        proofStatus = "این نسخه فقط درخواست‌های MEMBER را می‌پذیرد."
                                    } else {
                                        when (proofAcceptanceService.accept(
                                            proof = decoded.proof,
                                            identity = decoded.identity,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                        )) {
                                            EnrollmentProofAcceptanceResult.Accepted ->
                                                proofStatus = "درخواست امضاشده‌ی معتبر دریافت شد؛ در انتظار تأیید مالک خانواده است و عضویتی اضافه نشد."
                                            EnrollmentProofAcceptanceResult.InvalidOrExpired ->
                                                proofStatus = "امضا معتبر نیست یا این درخواست منقضی شده است."
                                            EnrollmentProofAcceptanceResult.ReplayDetected ->
                                                proofStatus = "این کد درخواست قبلاً روی همین دستگاه استفاده شده است."
                                            EnrollmentProofAcceptanceResult.NonceStoreUnavailable ->
                                                proofStatus = "ثبت امن این درخواست انجام نشد؛ دوباره تلاش کن."
                                        }
                                    }
                                } catch (_: Exception) {
                                    proofStatus = "کد ثبت دستگاه نادرست است یا تأیید نشد."
                                } finally {
                                    isProcessingProof = false
                                }
                            }
                        },
                        enabled = importedProofText.isNotBlank() && !isProcessingProof,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingProof) "در حال بررسی درخواست…" else "بررسی درخواست دریافتی") }
                    proofStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (pendingEnrollmentRequests.isNotEmpty()) {
                        Text("درخواست‌های در انتظار بررسی مالک", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        pendingEnrollmentRequests.forEach { request ->
                            val familyNameForRequest = familySpaces.firstOrNull { it.id == request.familySpaceId }?.name ?: "خانواده‌ی ناشناس"
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(familyNameForRequest, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "نقش درخواستی: ${request.requestedRole.name} · کلید دستگاه: ${request.deviceKeyId.take(16)}…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "به‌صورت محلی دریافت شد · در انتظار تصمیم مالک مورد اعتماد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text("ادعای دعوت‌نامه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedClaimText,
                        onValueChange = { importedClaimText = it.take(20000); claimStatus = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ادعای FMRC1 متقاضی را بچسبان") },
                        minLines = 3,
                        enabled = !isProcessingClaim
                    )
                    OutlinedButton(
                        onClick = {
                            isProcessingClaim = true
                            claimStatus = null
                            coroutineScope.launch {
                                try {
                                    val claim = SignedInvitationClaimTextCodec.decode(importedClaimText.trim())
                                    claimStatus = when (
                                        val result = claimAcceptanceService.verifyClaim(
                                            claim = claim,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                        )
                                    ) {
                                        is InvitationClaimAcceptanceResult.Verified ->
                                            "ادعا با درخواست در انتظار تطبیق داده شد؛ دعوت‌نامه را " +
                                                "${result.claim.inviterDeviceKeyId.take(16)}… ساخته است و تصمیم مالک هنوز جداست."
                                        InvitationClaimAcceptanceResult.RequestNotFound ->
                                            "هیچ درخواست در انتظاری روی این دستگاه با این ادعا یکی نیست."
                                        InvitationClaimAcceptanceResult.InvalidClaim ->
                                            "امضا، اثر انگشت کلید، نقش یا بازه‌ی زمانی تأیید نشد."
                                        InvitationClaimAcceptanceResult.InviterNotAuthorized ->
                                            "دستگاه دعوت‌کننده به‌عنوان عضوی مجاز به دعوت شناخته نشد."
                                        InvitationClaimAcceptanceResult.Unavailable ->
                                            "بررسی ادعا انجام نشد؛ بعداً دوباره تلاش کن."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    claimStatus = "کد ادعا نادرست است یا تأیید نشد."
                                } finally { isProcessingClaim = false }
                            }
                        },
                        enabled = importedClaimText.isNotBlank() && !isProcessingClaim,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingClaim) "در حال بررسی ادعا…" else "بررسی ادعای دعوت‌نامه") }
                    claimStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "امضای معتبر فقط کنترل کلید دستگاه را اثبات می‌کند؛ این نسخه فرستنده را احراز نمی‌کند، عضویت نمی‌دهد و محافظت تکرار را بین دستگاه‌ها همگام نمی‌کند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("تصمیم‌های مالک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("فقط دستگاهی که به‌عنوان مالک اول این نصب ثبت شده می‌تواند تصمیم امضا کند. تأیید یک اظهار امضاشده است و عضو اضافه یا دسترسی نمی‌دهد.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    pendingEnrollmentRequests.forEach { request ->
                        val ownerAnchor = initialOwners.firstOrNull { it.familySpaceId == request.familySpaceId }
                        val inboxEntry = inboxEntries[request.requestId]
                        val canDecide = deviceIdentity?.keyId != null &&
                            deviceIdentity?.keyId == ownerAnchor?.ownerDeviceKeyId &&
                            System.currentTimeMillis() < request.expiresAtEpochMillis &&
                            inboxEntry?.isTerminal != true
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("درخواست ${request.requestId.take(12)}… · ${request.deviceKeyId.take(16)}…",
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("خانواده: ${familySpaces.firstOrNull { it.id == request.familySpaceId }?.name ?: request.familySpaceId.take(12)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("وضعیت: ${inboxEntry?.state?.name ?: "UNAVAILABLE"}",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(enabled = canDecide && !isProcessingDecision, onClick = {
                                    isProcessingDecision = true
                                    coroutineScope.launch {
                                        try {
                                            decisionStatus = when (
                                                val result = ownerDecisionIssuanceService.issue(
                                                    request = request,
                                                    outcome = EnrollmentDecisionOutcome.APPROVED,
                                                    decidedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                                )
                                            ) {
                                                is OwnerDecisionIssuanceResult.Issued -> {
                                                    generatedDecisionText = result.decisionText
                                                    inboxRevision += 1
                                                    "تأیید امضاشده ساخته و ثبت شد؛ آن را کپی کن و برای متقاضی بفرست."
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    if (result.approved) {
                                                        "برای این درخواست از قبل تأییدی ثبت شده و همان کد دقیق نشان داده می‌شود."
                                                    } else {
                                                        "برای این درخواست از قبل ردی ثبت شده و همان کد دقیق نشان داده می‌شود."
                                                    }
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    "این درخواست از بازه‌ی تصمیم بیرون است."
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    "فقط دستگاه مالک اول مورد اعتماد می‌تواند تصمیم بگیرد."
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    "زمان تصمیم معتبر نیست."
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    "ثبت تصمیم انجام نشد و چیزی صادر نشد."
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = "امضا انجام نشد؛ این دستگاه باید مالک اول مورد اعتماد باشد و درخواست معتبر باشد."
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text("تأیید") }
                                OutlinedButton(enabled = canDecide && !isProcessingDecision, onClick = {
                                    isProcessingDecision = true
                                    coroutineScope.launch {
                                        try {
                                            decisionStatus = when (
                                                val result = ownerDecisionIssuanceService.issue(
                                                    request = request,
                                                    outcome = EnrollmentDecisionOutcome.REJECTED,
                                                    decidedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                                )
                                            ) {
                                                is OwnerDecisionIssuanceResult.Issued -> {
                                                    generatedDecisionText = result.decisionText
                                                    inboxRevision += 1
                                                    "رد امضاشده ساخته و ثبت شد؛ آن را کپی کن و برای متقاضی بفرست."
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    if (result.approved) {
                                                        "برای این درخواست از قبل تأییدی ثبت شده و همان کد دقیق نشان داده می‌شود."
                                                    } else {
                                                        "برای این درخواست از قبل ردی ثبت شده و همان کد دقیق نشان داده می‌شود."
                                                    }
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    "این درخواست از بازه‌ی تصمیم بیرون است."
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    "فقط دستگاه مالک اول مورد اعتماد می‌تواند تصمیم بگیرد."
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    "زمان تصمیم معتبر نیست."
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    "ثبت تصمیم انجام نشد و چیزی صادر نشد."
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = "امضا انجام نشد؛ این دستگاه باید مالک اول مورد اعتماد باشد و درخواست معتبر باشد."
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text("رد") }
                            }
                            if (!canDecide) Text("فقط دستگاه مالک اول مورد اعتماد می‌تواند تصمیم بگیرد و فقط پیش از انقضا.",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (generatedDecisionText.isNotBlank()) {
                        OutlinedTextField(value = generatedDecisionText, onValueChange = {}, readOnly = true,
                            modifier = Modifier.fillMaxWidth(), label = { Text("کد تصمیم امضاشده (FMOD1)") }, minLines = 3)
                        OutlinedButton(onClick = {
                            clipboardManager.setText(AnnotatedString(generatedDecisionText))
                            decisionStatus = "کد تصمیم کپی شد."
                        }, modifier = Modifier.fillMaxWidth()) { Text("کپی کد تصمیم") }
                    }
                    Text("دریافت تصمیم مالک", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = importedDecisionText,
                        onValueChange = { importedDecisionText = it.take(4000); decisionStatus = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("کد تصمیم FMOD1 را بچسبان") },
                        minLines = 3, enabled = !isProcessingDecision)
                    OutlinedButton(enabled = importedDecisionText.isNotBlank() && !isProcessingDecision,
                        modifier = Modifier.fillMaxWidth(), onClick = {
                            isProcessingDecision = true
                            coroutineScope.launch {
                                try {
                                    val decoded = EnrollmentDecisionTextCodec.decode(importedDecisionText.trim())
                                    decisionStatus = when (decisionAcceptanceService.accept(decoded, System.currentTimeMillis().coerceAtLeast(0L))) {
                                        EnrollmentDecisionAcceptanceResult.RECORDED ->
                                            if (decoded.outcome == EnrollmentDecisionOutcome.APPROVED)
                                                "تأیید مالک بررسی و ذخیره شد؛ عضویت هنوز ساخته نشده است."
                                            else "رد مالک بررسی و ذخیره شد."
                                        EnrollmentDecisionAcceptanceResult.ALREADY_RECORDED -> "دقیقاً همین تصمیم امضاشده قبلاً ثبت شده بود."
                                        EnrollmentDecisionAcceptanceResult.INVALID_OR_UNTRUSTED -> "امضا، مالک پین‌شده، درخواست یا زمان تأیید نشد."
                                        EnrollmentDecisionAcceptanceResult.REQUEST_NOT_PENDING -> "هیچ درخواست در انتظاری روی این دستگاه نیست."
                                        EnrollmentDecisionAcceptanceResult.CONFLICT -> "یک تصمیم ناسازگار از قبل ثبت شده است."
                                        EnrollmentDecisionAcceptanceResult.STORAGE_UNAVAILABLE -> "ذخیره‌ی امن تصمیم انجام نشد."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    decisionStatus = "کد تصمیم نادرست است یا تأیید نشد."
                                } finally { isProcessingDecision = false }
                            }
                        }) { Text(if (isProcessingDecision) "در حال بررسی…" else "بررسی و ذخیره‌ی تصمیم") }
                    decisionStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("تکمیل ثبت دستگاه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "روی دستگاه متقاضی، کد تصمیم تأییدشده‌ی مالک (FMOD1) را بچسبان و یک پذیرش امضا کن. سپس کد پذیرش FMJA1 را به دستگاه مالک اول ببر تا رکورد عضویت تأییدشده ساخته شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importedApprovalForAcceptance,
                        onValueChange = {
                            importedApprovalForAcceptance = it.take(4000)
                            generatedAcceptanceText = ""
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("تصمیم تأییدشده‌ی مالک (FMOD1)") },
                        minLines = 3,
                        enabled = !isProcessingAcceptance
                    )
                    Button(
                        onClick = {
                            isProcessingAcceptance = true
                            coroutineScope.launch {
                                try {
                                    val decision = EnrollmentDecisionTextCodec.decode(importedApprovalForAcceptance.trim())
                                    val identity = deviceKeyManager.getPublicIdentity()
                                        ?: throw IllegalStateException("هویت دستگاه در دسترس نیست.")
                                    val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                                        decision = decision,
                                        applicantIdentity = identity,
                                        acceptedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                    )
                                    generatedAcceptanceText = EnrollmentAcceptanceTextCodec.encode(signed)
                                    acceptanceStatus = "پذیرش متقاضی امضا شد؛ کد FMJA1 را به دستگاه مالک اول ببر."
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = "امضای پذیرش انجام نشد؛ بررسی کن که این تصمیم تأییدشده برای همین دستگاه باشد."
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedApprovalForAcceptance.isNotBlank() && deviceIdentity != null && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingAcceptance) "در حال امضای پذیرش…" else "امضای پذیرش متقاضی") }
                    if (generatedAcceptanceText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedAcceptanceText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("کد پذیرش امضاشده (FMJA1)") },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedAcceptanceText))
                                acceptanceStatus = "کد پذیرش کپی شد."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("کپی پذیرش FMJA1") }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("مالک: دریافت پذیرش متقاضی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedAcceptanceText,
                        onValueChange = {
                            importedAcceptanceText = it.take(7000)
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("پذیرش امضاشده (FMJA1) را بچسبان") },
                        minLines = 3,
                        enabled = !isProcessingAcceptance
                    )
                    OutlinedButton(
                        onClick = {
                            isProcessingAcceptance = true
                            coroutineScope.launch {
                                try {
                                    val acceptance = EnrollmentAcceptanceTextCodec.decode(importedAcceptanceText.trim())
                                    acceptanceStatus = when (
                                        enrollmentFinalizationService.finalize(
                                            acceptance = acceptance,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                        )
                                    ) {
                                        EnrollmentFinalizationOutcome.Finalized ->
                                            "عضویت روی این دستگاه نهایی و اتمی ذخیره شد."
                                        EnrollmentFinalizationOutcome.AlreadyFinalized ->
                                            "دقیقاً همین پذیرش قبلاً نهایی شده بود."
                                        EnrollmentFinalizationOutcome.InvalidOrUntrusted ->
                                            "پذیرش یا اعتماد مالک تأیید نشد."
                                        EnrollmentFinalizationOutcome.RequestNotPending ->
                                            "هیچ درخواست در انتظار منطبقی روی این دستگاه مالک نیست."
                                        EnrollmentFinalizationOutcome.Conflict ->
                                            "یک رکورد ثبت دستگاه ناسازگار از قبل وجود دارد."
                                        EnrollmentFinalizationOutcome.StorageUnavailable ->
                                            "نهایی‌سازی امن ثبت انجام نشد؛ بعداً دوباره تلاش کن."
                                        EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded ->
                                            "این دستگاه مالک هیچ رکوردی از صدور دقیقاً همان تصمیم ندارد."
                                        EnrollmentFinalizationOutcome.OwnerDecisionMismatch ->
                                            "پذیرش به تصمیمی اشاره می‌کند که این دستگاه مالک صادر نکرده است."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = "کد FMJA1 نادرست است یا پردازش نشد."
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedAcceptanceText.isNotBlank() && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingAcceptance) "در حال نهایی‌سازی…" else "بررسی و نهایی‌سازی عضویت") }
                    acceptanceStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بررسی و اعتماد به مالک خانواده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("کد FMOT1 مالک را بچسبان. امضای آن فقط مالکیت کلید درونش را اثبات می‌کند. اثر انگشت کامل را از یک کانال مورد اعتماد دیگر با مالک مقایسه کن و بعد پین کن.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = importedOwnerBundleText,
                        onValueChange = { importedOwnerBundleText = it.take(4000); ownerBundlePreview = null; ownerBundleStatus = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("بسته‌ی اعتماد مالک (FMOT1) را بچسبان") },
                        minLines = 3, enabled = !isPinningOwner)
                    OutlinedButton(onClick = {
                        try {
                            val decoded = InitialOwnerTrustBundleCodec.decode(importedOwnerBundleText.trim())
                            if (familySpaces.none { it.id == decoded.familySpaceId }) {
                                ownerBundlePreview = null
                                ownerBundleStatus = "این خانواده روی این دستگاه ذخیره نشده است."
                            } else {
                                ownerBundlePreview = decoded
                                ownerFingerprintConfirmation = ""
                                ownerBundleStatus = "امضا معتبر است؛ مقایسه‌ی مستقل اثر انگشت هنوز لازم است."
                            }
                        } catch (_: Exception) {
                            ownerBundlePreview = null
                            ownerBundleStatus = "بسته نادرست است یا امضایش معتبر نیست."
                        }
                    }, enabled = importedOwnerBundleText.isNotBlank() && !isPinningOwner,
                        modifier = Modifier.fillMaxWidth()) { Text("بررسی بسته‌ی مالک") }
                    ownerBundlePreview?.let { bundle ->
                        Text("شناسه‌ی خانواده: ${bundle.familySpaceId}", style = MaterialTheme.typography.bodySmall)
                        Text("اثر انگشت کلید مالک — همه‌ی نویسه‌ها را مقایسه کن:", style = MaterialTheme.typography.labelMedium)
                        Text(bundle.ownerDeviceKeyId, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = ownerFingerprintConfirmation,
                            onValueChange = { ownerFingerprintConfirmation = it.take(128) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("اثر انگشت تأییدشده‌ی مستقل را بنویس") },
                            singleLine = true, enabled = !isPinningOwner)
                        Button(onClick = {
                            isPinningOwner = true
                            coroutineScope.launch {
                                try {
                                    val result = initialOwnerPinRepository.pinInitialOwner(
                                        familySpaceId = bundle.familySpaceId,
                                        ownerMemberId = bundle.ownerMemberId,
                                        ownerDeviceKeyId = bundle.ownerDeviceKeyId,
                                        ownerPublicKeyBase64 = Base64.getEncoder().encodeToString(bundle.publicKeyBytes),
                                        establishedAtEpochMillis = bundle.establishedAtEpochMillis,
                                        confirmedFingerprint = ownerFingerprintConfirmation,
                                        pinnedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(bundle.establishedAtEpochMillis)
                                    )
                                    ownerBundleStatus = when (result) {
                                        InitialOwnerPinResult.PINNED -> "کلید مالک روی این دستگاه پین شد."
                                        InitialOwnerPinResult.ALREADY_PINNED -> "دقیقاً همین کلید مالک از قبل پین شده است."
                                        InitialOwnerPinResult.CONFLICT -> "کلید مالک دیگری پین شده و جایگزینی ممکن نیست."
                                    }
                                } catch (_: Exception) {
                                    ownerBundleStatus = "اثر انگشت یکی نیست یا خطای ذخیره‌سازی محلی."
                                } finally { isPinningOwner = false }
                            }
                        }, enabled = !isPinningOwner &&
                            ownerFingerprintConfirmation.trim().equals(bundle.ownerDeviceKeyId, ignoreCase = true),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(if (isPinningOwner) "در حال ذخیره…" else "تأیید اثر انگشت و پین مالک")
                        }
                    }
                    trustedOwners.forEach { owner ->
                        Text("مالک پین‌شده · ${owner.familySpaceId.take(12)}… · ${owner.ownerDeviceKeyId.take(16)}…",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ownerBundleStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("خانواده‌های شما", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = if (familySpaces.isEmpty()) {
                            "هنوز خانواده‌ای روی این دستگاه ذخیره نشده است."
                        } else {
                            "${familySpaces.size} خانواده روی این دستگاه ذخیره شده است."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), shape = MaterialTheme.shapes.small) {
                        Text(
                            if (familySpaces.isEmpty()) "خانواده‌ای نیست" else "فقط محلی",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    familySpaces.forEach { space ->
                        FamilySpaceRow(space)
                        val trust = initialOwners.firstOrNull { it.familySpaceId == space.id }
                        if (trust == null) {
                            OutlinedButton(
                                onClick = { bootstrapFamilySpaceId = space.id },
                                enabled = deviceIdentity != null && !isEstablishingOwner && displayName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("این دستگاه را مالک اول کن") }
                            if (deviceIdentity == null) {
                                Text("پیش از ثبت مالک اول، هویت امضای دستگاه را بساز.", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(
                                "مالک اول روی این دستگاه ثبت شد · کلید ${trust.ownerDeviceKeyId.take(16)}…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("دستگاه‌های تأییدشده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val selectedSpace = familySpaces.firstOrNull { it.id == selectedFamilySpaceId }
                    Text(
                        selectedSpace?.name?.let { "رکوردهای عضویت تأییدشده برای $it روی این دستگاه." }
                            ?: "برای دیدن رکوردهای عضویت تأییدشده یک خانواده بساز یا انتخاب کن.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedSpace != null && authenticatedDevices.isEmpty()) {
                        Text("هنوز دستگاهی برای این خانواده نهایی نشده است.")
                    }
                    authenticatedDevices.forEach { member ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(member.role.name.replace('_', ' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("کلید دستگاه: ${member.deviceKeyId}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "پیوستن: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(member.joinedAtEpochMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        "این رکوردها با پذیرش‌های تأییدشده‌ی متقاضیان پشتیبانی می‌شوند؛ فقط روی این نصب هستند و با دستگاه‌های دیگر همگام نمی‌شوند.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ساخت خانواده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it.take(FamilySpace.MAX_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("نام خانواده") },
                    supportingText = { Text("۱ تا ۶۰ نویسه · فقط روی همین دستگاه ذخیره می‌شود") },
                    singleLine = true
                )
                Button(
                    onClick = {
                        coroutineScope.launch {
                            runCatching {
                                familySpaceRepository.createFamilySpace(
                                    name = familyName,
                                    createdAtEpochMillis = System.currentTimeMillis()
                                )
                            }.onSuccess {
                                familyName = ""
                                snackbarHostState.showSnackbar("خانواده روی این دستگاه ذخیره شد.")
                            }.onFailure {
                                snackbarHostState.showSnackbar("ساخت خانواده انجام نشد؛ نام را بررسی کن.")
                            }
                        }
                    },
                    enabled = profile != null && familyName.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ساخت خانواده") }
                OutlinedButton(
                    onClick = { coroutineScope.launch { snackbarHostState.showSnackbar("پیوستن با دعوت‌نامه هنوز از اینجا ممکن نیست.") } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("پیوستن با دعوت‌نامه") }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حریم خصوصی در طراحی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    InfoRow("پلتفرم", "اندروید ۱۲ و جدیدتر")
                    InfoRow("ذخیره‌سازی", "خانواده‌ها روی همین دستگاه ذخیره می‌شوند")
                    InfoRow("شبکه", "هیچ اتصالی برقرار نمی‌شود")
                    InfoRow("رمزنگاری", "هنوز پیکربندی نشده است")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("پیش‌نمایش اولیه · فقط ذخیره‌سازی محلی خانواده",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FamilySpaceRow(space: FamilySpace) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(space.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text("شناسه‌ی محلی: ${space.id.take(8)}…", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
