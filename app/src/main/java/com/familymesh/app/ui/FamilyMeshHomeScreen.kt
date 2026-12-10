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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.app.ui.components.MeshTopBar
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

/**
 * The setup screen: this installation's identity and the local enrollment steps.
 *
 * Every step here is device-local and manual, so the screen says what each code
 * proves and never implies that a step has an effect on another device.
 */
@Composable
fun FamilyMeshHomeScreen() {
    val context = LocalContext.current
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
                is DeviceKeyManagerException.CorruptKeyMaterial ->
                    context.getString(R.string.setup_identity_needs_recovery)
                else -> context.getString(R.string.setup_identity_storage_unavailable)
            }
        } catch (_: Exception) {
            identityError = context.getString(R.string.setup_identity_unreadable)
        }
    }

    Scaffold(
        topBar = { MeshTopBar(title = stringResource(R.string.nav_setup)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(contentPadding).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            bootstrapFamilySpaceId?.let { familyId ->
                val targetSpace = familySpaces.firstOrNull { it.id == familyId }
                AlertDialog(
                    onDismissRequest = { if (!isEstablishingOwner) bootstrapFamilySpaceId = null },
                    title = { Text(stringResource(R.string.setup_owner_dialog_title)) },
                    text = {
                        Text(
                            stringResource(
                                R.string.setup_owner_dialog_text,
                                targetSpace?.name ?: stringResource(R.string.setup_this_family)
                            )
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
                                            context.getString(
                                                if (established) R.string.setup_owner_established
                                                else R.string.setup_owner_already_established
                                            )
                                        )
                                    } catch (_: Exception) {
                                        snackbarHostState.showSnackbar(context.getString(R.string.setup_owner_failed))
                                    } finally {
                                        isEstablishingOwner = false
                                        bootstrapFamilySpaceId = null
                                    }
                                }
                            }
                        ) {
                            Text(
                                stringResource(
                                    if (isEstablishingOwner) R.string.setup_saving else R.string.setup_confirm_owner
                                )
                            )
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            enabled = !isEstablishingOwner,
                            onClick = { bootstrapFamilySpaceId = null }
                        ) { Text(stringResource(R.string.setup_cancel)) }
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("FamilyMesh", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.setup_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.setup_profile_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_display_name_label)) },
                        singleLine = true,
                        supportingText = { Text(stringResource(R.string.setup_display_name_supporting)) }
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                runCatching { profileRepository.updateDisplayName(displayName) }
                                    .onSuccess {
                                        snackbarHostState.showSnackbar(context.getString(R.string.setup_display_name_saved))
                                    }
                                    .onFailure {
                                        snackbarHostState.showSnackbar(context.getString(R.string.setup_display_name_required))
                                    }
                            }
                        },
                        enabled = profile != null && displayName.isNotBlank() && displayName.trim() != profile?.displayName,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.setup_save_profile)) }
                    Text(
                        text = if (profile == null) {
                            stringResource(R.string.setup_profile_preparing)
                        } else {
                            stringResource(R.string.setup_local_device_id, profile!!.deviceId.take(8))
                        },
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
                    Text(
                        stringResource(R.string.setup_identity_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (deviceIdentity != null) {
                        val protectionLabel = stringResource(
                            when (keySecurityLevel) {
                                DeviceKeySecurityLevel.SOFTWARE -> R.string.setup_protection_software
                                DeviceKeySecurityLevel.TRUSTED_ENVIRONMENT -> R.string.setup_protection_trusted_environment
                                DeviceKeySecurityLevel.STRONGBOX -> R.string.setup_protection_strongbox
                                DeviceKeySecurityLevel.UNKNOWN, null -> R.string.setup_protection_unknown
                            }
                        )
                        Text(
                            stringResource(R.string.setup_public_key_id, deviceIdentity!!.keyId.take(16)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            stringResource(R.string.setup_key_protection, protectionLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            stringResource(R.string.setup_identity_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            identityError ?: stringResource(R.string.setup_identity_none),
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
                                        snackbarHostState.showSnackbar(context.getString(R.string.setup_identity_created))
                                    } catch (failure: DeviceKeyManagerException) {
                                        identityError = when (failure) {
                                            is DeviceKeyManagerException.IdentityAlreadyExists ->
                                                context.getString(R.string.setup_identity_exists)
                                            is DeviceKeyManagerException.KeyMaterialMissing,
                                            is DeviceKeyManagerException.KeyInvalidated,
                                            is DeviceKeyManagerException.CorruptKeyMaterial ->
                                                context.getString(R.string.setup_identity_needs_recovery_no_replace)
                                            else -> context.getString(R.string.setup_identity_create_failed)
                                        }
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } catch (_: Exception) {
                                        identityError = context.getString(R.string.setup_identity_create_failed)
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } finally {
                                        isCreatingIdentity = false
                                    }
                                }
                            },
                            enabled = !isCreatingIdentity && identityError == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(
                                    if (isCreatingIdentity) R.string.setup_creating_identity
                                    else R.string.setup_create_identity
                                )
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.setup_proof_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.setup_proof_section_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (familySpaces.isEmpty()) {
                        Text(stringResource(R.string.setup_proof_create_family_first))
                    } else {
                        Text(stringResource(R.string.setup_choose_family), style = MaterialTheme.typography.labelLarge)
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
                                    proofStatus = context.getString(R.string.setup_proof_needs_identity)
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
                                            proofStatus = context.getString(R.string.setup_proof_created)
                                        } catch (_: Exception) {
                                            proofStatus = context.getString(R.string.setup_proof_failed)
                                        } finally {
                                            isProcessingProof = false
                                        }
                                    }
                                }
                            },
                            enabled = deviceIdentity != null && selectedFamilySpaceId.isNotBlank() && !isProcessingProof,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(
                                    if (isProcessingProof) R.string.setup_creating_proof else R.string.setup_create_proof
                                )
                            )
                        }
                    }
                    if (generatedProofText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedProofText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.setup_proof_code_label)) },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedProofText))
                                proofStatus = context.getString(R.string.setup_proof_copied)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.setup_copy_proof)) }
                    }
                    Text(
                        stringResource(R.string.setup_receive_request),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = importedProofText,
                        onValueChange = { importedProofText = it.take(6000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_proof_paste_label)) },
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
                                        proofStatus = context.getString(R.string.setup_proof_unknown_family)
                                    } else if (decoded.proof.requestedRole != FamilyRole.MEMBER) {
                                        proofStatus = context.getString(R.string.setup_proof_member_only)
                                    } else {
                                        when (proofAcceptanceService.accept(
                                            proof = decoded.proof,
                                            identity = decoded.identity,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                        )) {
                                            EnrollmentProofAcceptanceResult.Accepted ->
                                                proofStatus = context.getString(R.string.setup_proof_accepted)
                                            EnrollmentProofAcceptanceResult.InvalidOrExpired ->
                                                proofStatus = context.getString(R.string.setup_proof_invalid_or_expired)
                                            EnrollmentProofAcceptanceResult.ReplayDetected ->
                                                proofStatus = context.getString(R.string.setup_proof_replay)
                                            EnrollmentProofAcceptanceResult.NonceStoreUnavailable ->
                                                proofStatus = context.getString(R.string.setup_proof_nonce_unavailable)
                                        }
                                    }
                                } catch (_: Exception) {
                                    proofStatus = context.getString(R.string.setup_proof_malformed)
                                } finally {
                                    isProcessingProof = false
                                }
                            }
                        },
                        enabled = importedProofText.isNotBlank() && !isProcessingProof,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingProof) R.string.setup_checking_proof else R.string.setup_check_proof
                            )
                        )
                    }
                    proofStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (pendingEnrollmentRequests.isNotEmpty()) {
                        Text(
                            stringResource(R.string.setup_pending_owner_review),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        pendingEnrollmentRequests.forEach { request ->
                            val familyNameForRequest = familySpaces.firstOrNull { it.id == request.familySpaceId }?.name
                                ?: stringResource(R.string.setup_unknown_family)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(familyNameForRequest, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    stringResource(
                                        R.string.setup_proof_request_row,
                                        request.requestedRole.name,
                                        request.deviceKeyId.take(16)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.setup_proof_pending_local),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.setup_claim_section),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = importedClaimText,
                        onValueChange = { importedClaimText = it.take(20000); claimStatus = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_claim_paste_label)) },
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
                                            context.getString(
                                                R.string.setup_claim_verified,
                                                result.claim.inviterDeviceKeyId.take(16)
                                            )
                                        InvitationClaimAcceptanceResult.RequestNotFound ->
                                            context.getString(R.string.setup_claim_request_not_found)
                                        InvitationClaimAcceptanceResult.InvalidClaim ->
                                            context.getString(R.string.setup_claim_invalid)
                                        InvitationClaimAcceptanceResult.InviterNotAuthorized ->
                                            context.getString(R.string.setup_claim_inviter_not_authorized)
                                        InvitationClaimAcceptanceResult.Unavailable ->
                                            context.getString(R.string.setup_claim_unavailable)
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    claimStatus = context.getString(R.string.setup_claim_malformed)
                                } finally { isProcessingClaim = false }
                            }
                        },
                        enabled = importedClaimText.isNotBlank() && !isProcessingClaim,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingClaim) R.string.setup_checking_claim else R.string.setup_check_claim
                            )
                        )
                    }
                    claimStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        stringResource(R.string.chat_claim_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.setup_owner_decisions),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.setup_owner_decisions_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    pendingEnrollmentRequests.forEach { request ->
                        val ownerAnchor = initialOwners.firstOrNull { it.familySpaceId == request.familySpaceId }
                        val inboxEntry = inboxEntries[request.requestId]
                        val canDecide = deviceIdentity?.keyId != null &&
                            deviceIdentity?.keyId == ownerAnchor?.ownerDeviceKeyId &&
                            System.currentTimeMillis() < request.expiresAtEpochMillis &&
                            inboxEntry?.isTerminal != true
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(
                                    R.string.setup_owner_request_row,
                                    request.requestId.take(12),
                                    request.deviceKeyId.take(16)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                stringResource(
                                    R.string.inspected_family,
                                    familySpaces.firstOrNull { it.id == request.familySpaceId }?.name
                                        ?: request.familySpaceId.take(12)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                stringResource(
                                    R.string.setup_owner_state_row,
                                    inboxEntry?.state?.name ?: "UNAVAILABLE"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                                    context.getString(R.string.setup_decision_approved_issued)
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    context.getString(
                                                        if (result.approved) R.string.setup_decision_already_approved
                                                        else R.string.setup_decision_already_rejected
                                                    )
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    context.getString(R.string.setup_decision_not_decidable)
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    context.getString(R.string.setup_decision_no_owner)
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    context.getString(R.string.setup_decision_invalid_time)
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    context.getString(R.string.setup_decision_unavailable)
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = context.getString(R.string.setup_decision_failed)
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text(stringResource(R.string.setup_approve)) }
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
                                                    context.getString(R.string.setup_decision_rejected_issued)
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    context.getString(
                                                        if (result.approved) R.string.setup_decision_already_approved
                                                        else R.string.setup_decision_already_rejected
                                                    )
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    context.getString(R.string.setup_decision_not_decidable)
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    context.getString(R.string.setup_decision_no_owner)
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    context.getString(R.string.setup_decision_invalid_time)
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    context.getString(R.string.setup_decision_unavailable)
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = context.getString(R.string.setup_decision_failed)
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text(stringResource(R.string.setup_reject)) }
                            }
                            if (!canDecide) Text(
                                stringResource(R.string.setup_decision_owner_only_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (generatedDecisionText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedDecisionText, onValueChange = {}, readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.setup_decision_code_label)) }, minLines = 3
                        )
                        OutlinedButton(onClick = {
                            clipboardManager.setText(AnnotatedString(generatedDecisionText))
                            decisionStatus = context.getString(R.string.setup_decision_copied)
                        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.setup_copy_decision)) }
                    }
                    Text(
                        stringResource(R.string.setup_receive_decision),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(value = importedDecisionText,
                        onValueChange = { importedDecisionText = it.take(4000); decisionStatus = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_decision_paste_label)) },
                        minLines = 3, enabled = !isProcessingDecision)
                    OutlinedButton(enabled = importedDecisionText.isNotBlank() && !isProcessingDecision,
                        modifier = Modifier.fillMaxWidth(), onClick = {
                            isProcessingDecision = true
                            coroutineScope.launch {
                                try {
                                    val decoded = EnrollmentDecisionTextCodec.decode(importedDecisionText.trim())
                                    decisionStatus = when (decisionAcceptanceService.accept(decoded, System.currentTimeMillis().coerceAtLeast(0L))) {
                                        EnrollmentDecisionAcceptanceResult.RECORDED ->
                                            context.getString(
                                                if (decoded.outcome == EnrollmentDecisionOutcome.APPROVED) {
                                                    R.string.setup_decision_recorded_approved
                                                } else {
                                                    R.string.setup_decision_recorded_rejected
                                                }
                                            )
                                        EnrollmentDecisionAcceptanceResult.ALREADY_RECORDED ->
                                            context.getString(R.string.setup_decision_already_recorded)
                                        EnrollmentDecisionAcceptanceResult.INVALID_OR_UNTRUSTED ->
                                            context.getString(R.string.setup_decision_invalid_or_untrusted)
                                        EnrollmentDecisionAcceptanceResult.REQUEST_NOT_PENDING ->
                                            context.getString(R.string.setup_decision_no_pending_request)
                                        EnrollmentDecisionAcceptanceResult.CONFLICT ->
                                            context.getString(R.string.setup_decision_conflict)
                                        EnrollmentDecisionAcceptanceResult.STORAGE_UNAVAILABLE ->
                                            context.getString(R.string.setup_decision_storage_unavailable)
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    decisionStatus = context.getString(R.string.setup_decision_malformed)
                                } finally { isProcessingDecision = false }
                            }
                        }) {
                        Text(
                            stringResource(
                                if (isProcessingDecision) R.string.setup_checking
                                else R.string.setup_check_and_store_decision
                            )
                        )
                    }
                    decisionStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.setup_finalization_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.setup_finalization_note),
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
                        label = { Text(stringResource(R.string.setup_approval_for_acceptance_label)) },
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
                                        ?: throw IllegalStateException(context.getString(R.string.setup_identity_unavailable))
                                    val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                                        decision = decision,
                                        applicantIdentity = identity,
                                        acceptedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                    )
                                    generatedAcceptanceText = EnrollmentAcceptanceTextCodec.encode(signed)
                                    acceptanceStatus = context.getString(R.string.setup_acceptance_signed)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = context.getString(R.string.setup_acceptance_failed)
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedApprovalForAcceptance.isNotBlank() && deviceIdentity != null && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingAcceptance) R.string.setup_signing_acceptance
                                else R.string.setup_sign_acceptance
                            )
                        )
                    }
                    if (generatedAcceptanceText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedAcceptanceText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.setup_acceptance_code_label)) },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedAcceptanceText))
                                acceptanceStatus = context.getString(R.string.setup_acceptance_copied)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.setup_copy_acceptance)) }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text(
                        stringResource(R.string.setup_finalization_owner_section),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = importedAcceptanceText,
                        onValueChange = {
                            importedAcceptanceText = it.take(7000)
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_acceptance_paste_label)) },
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
                                            context.getString(R.string.setup_finalized)
                                        EnrollmentFinalizationOutcome.AlreadyFinalized ->
                                            context.getString(R.string.setup_already_finalized)
                                        EnrollmentFinalizationOutcome.InvalidOrUntrusted ->
                                            context.getString(R.string.setup_finalize_invalid_or_untrusted)
                                        EnrollmentFinalizationOutcome.RequestNotPending ->
                                            context.getString(R.string.setup_finalize_no_pending_request)
                                        EnrollmentFinalizationOutcome.Conflict ->
                                            context.getString(R.string.setup_finalize_conflict)
                                        EnrollmentFinalizationOutcome.StorageUnavailable ->
                                            context.getString(R.string.setup_finalize_storage_unavailable)
                                        EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded ->
                                            context.getString(R.string.setup_owner_decision_not_recorded)
                                        EnrollmentFinalizationOutcome.OwnerDecisionMismatch ->
                                            context.getString(R.string.setup_owner_decision_mismatch)
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = context.getString(R.string.setup_acceptance_malformed)
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedAcceptanceText.isNotBlank() && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingAcceptance) R.string.setup_finalizing
                                else R.string.setup_check_and_finalize
                            )
                        )
                    }
                    acceptanceStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.setup_trust_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.setup_trust_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = importedOwnerBundleText,
                        onValueChange = { importedOwnerBundleText = it.take(4000); ownerBundlePreview = null; ownerBundleStatus = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_owner_bundle_label)) },
                        minLines = 3, enabled = !isPinningOwner)
                    OutlinedButton(onClick = {
                        try {
                            val decoded = InitialOwnerTrustBundleCodec.decode(importedOwnerBundleText.trim())
                            if (familySpaces.none { it.id == decoded.familySpaceId }) {
                                ownerBundlePreview = null
                                ownerBundleStatus = context.getString(R.string.setup_family_not_stored)
                            } else {
                                ownerBundlePreview = decoded
                                ownerFingerprintConfirmation = ""
                                ownerBundleStatus = context.getString(R.string.setup_bundle_signature_valid)
                            }
                        } catch (_: Exception) {
                            ownerBundlePreview = null
                            ownerBundleStatus = context.getString(R.string.setup_bundle_invalid)
                        }
                    }, enabled = importedOwnerBundleText.isNotBlank() && !isPinningOwner,
                        modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.setup_check_owner_bundle)) }
                    ownerBundlePreview?.let { bundle ->
                        Text(stringResource(R.string.setup_family_id_row, bundle.familySpaceId), style = MaterialTheme.typography.bodySmall)
                        Text(
                            stringResource(R.string.setup_owner_fingerprint_compare),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(bundle.ownerDeviceKeyId, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = ownerFingerprintConfirmation,
                            onValueChange = { ownerFingerprintConfirmation = it.take(128) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.setup_confirmed_fingerprint_label)) },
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
                                        InitialOwnerPinResult.PINNED -> context.getString(R.string.setup_owner_pinned)
                                        InitialOwnerPinResult.ALREADY_PINNED -> context.getString(R.string.setup_owner_already_pinned)
                                        InitialOwnerPinResult.CONFLICT -> context.getString(R.string.setup_owner_pin_conflict)
                                    }
                                } catch (_: Exception) {
                                    ownerBundleStatus = context.getString(R.string.setup_owner_pin_failed)
                                } finally { isPinningOwner = false }
                            }
                        }, enabled = !isPinningOwner &&
                            ownerFingerprintConfirmation.trim().equals(bundle.ownerDeviceKeyId, ignoreCase = true),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(
                                stringResource(
                                    if (isPinningOwner) R.string.setup_saving else R.string.setup_confirm_and_pin_owner
                                )
                            )
                        }
                    }
                    trustedOwners.forEach { owner ->
                        Text(
                            stringResource(
                                R.string.setup_pinned_owner_row,
                                owner.familySpaceId.take(12),
                                owner.ownerDeviceKeyId.take(16)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ownerBundleStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.setup_families_section), style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = if (familySpaces.isEmpty()) {
                            stringResource(R.string.setup_no_families)
                        } else {
                            stringResource(R.string.setup_family_count, familySpaces.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), shape = MaterialTheme.shapes.small) {
                        Text(
                            stringResource(
                                if (familySpaces.isEmpty()) R.string.setup_none else R.string.setup_local_only
                            ),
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
                            ) { Text(stringResource(R.string.setup_make_initial_owner)) }
                            if (deviceIdentity == null) {
                                Text(
                                    stringResource(R.string.setup_make_owner_needs_identity),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            Text(
                                stringResource(R.string.setup_owner_established_row, trust.ownerDeviceKeyId.take(16)),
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
                    Text(
                        stringResource(R.string.chat_devices),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val selectedSpace = familySpaces.firstOrNull { it.id == selectedFamilySpaceId }
                    Text(
                        if (selectedSpace != null) {
                            stringResource(R.string.setup_devices_for_family, selectedSpace.name)
                        } else {
                            stringResource(R.string.setup_devices_choose_family)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedSpace != null && authenticatedDevices.isEmpty()) {
                        Text(stringResource(R.string.setup_no_devices))
                    }
                    authenticatedDevices.forEach { member ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(member.role.name.replace('_', ' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.setup_device_key_row, member.deviceKeyId), style = MaterialTheme.typography.bodySmall)
                            Text(
                                stringResource(
                                    R.string.setup_joined_row,
                                    java.text.DateFormat.getDateTimeInstance().format(java.util.Date(member.joinedAtEpochMillis))
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.setup_devices_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.setup_create_family_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it.take(FamilySpace.MAX_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.setup_family_name_label)) },
                    supportingText = { Text(stringResource(R.string.setup_family_name_supporting)) },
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
                                snackbarHostState.showSnackbar(context.getString(R.string.setup_family_created))
                            }.onFailure {
                                snackbarHostState.showSnackbar(context.getString(R.string.setup_family_create_failed))
                            }
                        }
                    },
                    enabled = profile != null && familyName.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.setup_create_family_title)) }
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.setup_join_unavailable))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.setup_join_with_invitation)) }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.setup_privacy_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    InfoRow(
                        stringResource(R.string.setup_privacy_platform_label),
                        stringResource(R.string.setup_privacy_platform_value)
                    )
                    InfoRow(
                        stringResource(R.string.setup_privacy_storage_label),
                        stringResource(R.string.setup_privacy_storage_value)
                    )
                    InfoRow(
                        stringResource(R.string.setup_privacy_network_label),
                        stringResource(R.string.setup_privacy_network_value)
                    )
                    InfoRow(
                        stringResource(R.string.setup_privacy_crypto_label),
                        stringResource(R.string.setup_privacy_crypto_value)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(R.string.setup_footer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
        Text(
            stringResource(R.string.setup_local_id_row, space.id.take(8)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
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
