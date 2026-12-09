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
                is DeviceKeyManagerException.CorruptKeyMaterial -> "This device identity needs recovery. It will not be replaced automatically."
                else -> "Device identity storage is temporarily unavailable."
            }
        } catch (_: Exception) {
            identityError = "Could not read this device's signing identity."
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
                    title = { Text("Establish initial owner?") },
                    text = {
                        Text(
                            "This records this device's signing key as the first owner of ${targetSpace?.name ?: "this family space"} on this installation only. It does not prove ownership to other devices."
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
                                            if (established) "Initial owner recorded locally."
                                            else "An initial owner is already recorded for this family space."
                                        )
                                    } catch (_: Exception) {
                                        snackbarHostState.showSnackbar("Could not establish the initial owner.")
                                    } finally {
                                        isEstablishingOwner = false
                                        bootstrapFamilySpaceId = null
                                    }
                                }
                            }
                        ) { Text(if (isEstablishingOwner) "Saving…" else "Confirm initial owner") }
                    },
                    dismissButton = {
                        OutlinedButton(
                            enabled = !isEstablishingOwner,
                            onClick = { bootstrapFamilySpaceId = null }
                        ) { Text("Cancel") }
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FamilyMesh", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("A private space for your family", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("This device's profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Display name") },
                        singleLine = true,
                        supportingText = { Text("Stored only on this device · Up to 40 characters") }
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                runCatching { profileRepository.updateDisplayName(displayName) }
                                    .onSuccess { snackbarHostState.showSnackbar("Display name saved on this device.") }
                                    .onFailure { snackbarHostState.showSnackbar("Enter a display name first.") }
                            }
                        },
                        enabled = profile != null && displayName.isNotBlank() && displayName.trim() != profile?.displayName,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save profile") }
                    Text(
                        text = if (profile == null) "Preparing local profile…" else "Local device ID: ${profile!!.deviceId.take(8)}…",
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
                    Text("Device signing identity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (deviceIdentity != null) {
                        Text("Public key ID: ${deviceIdentity!!.keyId.take(16)}…", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Key protection: " + when (keySecurityLevel) {
                                DeviceKeySecurityLevel.SOFTWARE -> "Software-backed"
                                DeviceKeySecurityLevel.TRUSTED_ENVIRONMENT -> "Trusted environment"
                                DeviceKeySecurityLevel.STRONGBOX -> "StrongBox"
                                DeviceKeySecurityLevel.UNKNOWN, null -> "Unknown"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "This proves possession of a device key only. It does not enroll this device in a family.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            identityError ?: "No signing identity has been created on this device.",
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
                                        snackbarHostState.showSnackbar("Device signing identity created locally.")
                                    } catch (failure: DeviceKeyManagerException) {
                                        identityError = when (failure) {
                                            is DeviceKeyManagerException.IdentityAlreadyExists -> "A device identity already exists. Refresh the app state before continuing."
                                            is DeviceKeyManagerException.KeyMaterialMissing,
                                            is DeviceKeyManagerException.KeyInvalidated,
                                            is DeviceKeyManagerException.CorruptKeyMaterial -> "Device identity recovery is required. No replacement was created."
                                            else -> "Could not create a device signing identity."
                                        }
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } catch (_: Exception) {
                                        identityError = "Could not create a device signing identity."
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } finally {
                                        isCreatingIdentity = false
                                    }
                                }
                            },
                            enabled = !isCreatingIdentity && identityError == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isCreatingIdentity) "Creating identity…" else "Create device signing identity")
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Device enrollment proof", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Create a short-lived, signed MEMBER request for a family space on this device. Share the code with the family administrator.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (familySpaces.isEmpty()) {
                        Text("Create a family space first. This device can only prepare a request for a locally known family-space ID.")
                    } else {
                        Text("Choose family space", style = MaterialTheme.typography.labelLarge)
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
                                    proofStatus = "Create this device's signing identity first."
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
                                            proofStatus = "Signed request created. It expires in 15 minutes."
                                        } catch (_: Exception) {
                                            proofStatus = "Could not create the signed request. Check the device identity and try again."
                                        } finally {
                                            isProcessingProof = false
                                        }
                                    }
                                }
                            },
                            enabled = deviceIdentity != null && selectedFamilySpaceId.isNotBlank() && !isProcessingProof,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (isProcessingProof) "Creating request…" else "Create signed request") }
                    }
                    if (generatedProofText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedProofText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Share this enrollment code") },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedProofText))
                                proofStatus = "Enrollment code copied."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copy enrollment code") }
                    }
                    Text("Receive a request", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedProofText,
                        onValueChange = { importedProofText = it.take(6000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Paste enrollment code") },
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
                                        proofStatus = "This code refers to a family space not saved on this device."
                                    } else if (decoded.proof.requestedRole != FamilyRole.MEMBER) {
                                        proofStatus = "Only MEMBER requests are accepted by this preview."
                                    } else {
                                        when (proofAcceptanceService.accept(
                                            proof = decoded.proof,
                                            identity = decoded.identity,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                        )) {
                                            EnrollmentProofAcceptanceResult.Accepted ->
                                                proofStatus = "Valid signed request received. It is pending family-owner approval; no membership was added."
                                            EnrollmentProofAcceptanceResult.InvalidOrExpired ->
                                                proofStatus = "The signature is invalid or this request has expired."
                                            EnrollmentProofAcceptanceResult.ReplayDetected ->
                                                proofStatus = "This request code has already been used on this device."
                                            EnrollmentProofAcceptanceResult.NonceStoreUnavailable ->
                                                proofStatus = "Could not safely record this request. Please try again."
                                        }
                                    }
                                } catch (_: Exception) {
                                    proofStatus = "The enrollment code is malformed or could not be verified."
                                } finally {
                                    isProcessingProof = false
                                }
                            }
                        },
                        enabled = importedProofText.isNotBlank() && !isProcessingProof,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingProof) "Checking request…" else "Verify received request") }
                    proofStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (pendingEnrollmentRequests.isNotEmpty()) {
                        Text("Requests awaiting owner review", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        pendingEnrollmentRequests.forEach { request ->
                            val familyNameForRequest = familySpaces.firstOrNull { it.id == request.familySpaceId }?.name ?: "Unknown family space"
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(familyNameForRequest, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Role requested: ${request.requestedRole.name} · Device key: ${request.deviceKeyId.take(16)}…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Received locally · Awaiting a trusted owner decision",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text("Invitation claim", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedClaimText,
                        onValueChange = { importedClaimText = it.take(20000); claimStatus = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Paste the applicant's FMRC1 claim") },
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
                                            "Claim verified against the pending request. The invitation was created by " +
                                                "${result.claim.inviterDeviceKeyId.take(16)}…; the owner decision is still separate."
                                        InvitationClaimAcceptanceResult.RequestNotFound ->
                                            "No pending request on this device matches that claim."
                                        InvitationClaimAcceptanceResult.InvalidClaim ->
                                            "A signature, the key fingerprint, the role, or the window did not verify."
                                        InvitationClaimAcceptanceResult.InviterNotAuthorized ->
                                            "The inviting device does not resolve as a member allowed to invite."
                                        InvitationClaimAcceptanceResult.Unavailable ->
                                            "Could not check the claim. Try again later."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    claimStatus = "The claim code is malformed or could not be verified."
                                } finally { isProcessingClaim = false }
                            }
                        },
                        enabled = importedClaimText.isNotBlank() && !isProcessingClaim,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingClaim) "Checking claim…" else "Check invitation claim") }
                    claimStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "A valid signature proves control of the device key only. This preview does not authenticate the sender, approve membership, or synchronize replay protection between devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Owner decisions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Only the device recorded as this installation's initial owner can sign a decision. An approval is a signed statement; it does not add a member or grant access.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    pendingEnrollmentRequests.forEach { request ->
                        val ownerAnchor = initialOwners.firstOrNull { it.familySpaceId == request.familySpaceId }
                        val inboxEntry = inboxEntries[request.requestId]
                        val canDecide = deviceIdentity?.keyId != null &&
                            deviceIdentity?.keyId == ownerAnchor?.ownerDeviceKeyId &&
                            System.currentTimeMillis() < request.expiresAtEpochMillis &&
                            inboxEntry?.isTerminal != true
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Request ${request.requestId.take(12)}… · ${request.deviceKeyId.take(16)}…",
                                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Family: ${familySpaces.firstOrNull { it.id == request.familySpaceId }?.name ?: request.familySpaceId.take(12)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("State: ${inboxEntry?.state?.name ?: "UNAVAILABLE"}",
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
                                                    "Signed approval created and recorded. Copy it and send it to the applicant."
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    if (result.approved) {
                                                        "An approval is already recorded for this request; its exact code is shown."
                                                    } else {
                                                        "A rejection is already recorded for this request; its exact code is shown instead."
                                                    }
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    "This request is outside its decision window."
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    "Only the trusted initial-owner device can decide."
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    "The decision time is not valid."
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    "Could not record the decision, so nothing was issued."
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = "Could not sign: this device must be the trusted initial owner and the request must be valid."
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text("Approve") }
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
                                                    "Signed rejection created and recorded. Copy it and send it to the applicant."
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    if (result.approved) {
                                                        "An approval is already recorded for this request; its exact code is shown instead."
                                                    } else {
                                                        "A rejection is already recorded for this request; its exact code is shown."
                                                    }
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    "This request is outside its decision window."
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    "Only the trusted initial-owner device can decide."
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    "The decision time is not valid."
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    "Could not record the decision, so nothing was issued."
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = "Could not sign: this device must be the trusted initial owner and the request must be valid."
                                        } finally { isProcessingDecision = false }
                                    }
                                }) { Text("Reject") }
                            }
                            if (!canDecide) Text("Only the trusted initial-owner device can decide, and only before expiry.",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (generatedDecisionText.isNotBlank()) {
                        OutlinedTextField(value = generatedDecisionText, onValueChange = {}, readOnly = true,
                            modifier = Modifier.fillMaxWidth(), label = { Text("Signed decision code (FMOD1)") }, minLines = 3)
                        OutlinedButton(onClick = {
                            clipboardManager.setText(AnnotatedString(generatedDecisionText))
                            decisionStatus = "Decision code copied."
                        }, modifier = Modifier.fillMaxWidth()) { Text("Copy decision code") }
                    }
                    Text("Import an owner decision", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = importedDecisionText,
                        onValueChange = { importedDecisionText = it.take(4000); decisionStatus = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Paste FMOD1 decision code") },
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
                                                "Owner approval verified and saved. Membership has not yet been created."
                                            else "Owner rejection verified and saved."
                                        EnrollmentDecisionAcceptanceResult.ALREADY_RECORDED -> "This exact signed decision was already recorded."
                                        EnrollmentDecisionAcceptanceResult.INVALID_OR_UNTRUSTED -> "Signature, pinned owner, request, or timestamp did not verify."
                                        EnrollmentDecisionAcceptanceResult.REQUEST_NOT_PENDING -> "No matching pending request exists on this device."
                                        EnrollmentDecisionAcceptanceResult.CONFLICT -> "A conflicting decision is already recorded."
                                        EnrollmentDecisionAcceptanceResult.STORAGE_UNAVAILABLE -> "Could not safely save the decision."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    decisionStatus = "The decision code is malformed or could not be verified."
                                } finally { isProcessingDecision = false }
                            }
                        }) { Text(if (isProcessingDecision) "Verifying…" else "Verify and save decision") }
                    decisionStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Complete device enrollment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "On the applicant device, paste the owner's approved FMOD1 decision and sign an acceptance. Then transfer the FMJA1 acceptance back to the initial-owner device to create the authenticated membership record.",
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
                        label = { Text("Approved owner decision (FMOD1)") },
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
                                        ?: throw IllegalStateException("Device identity is unavailable.")
                                    val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                                        decision = decision,
                                        applicantIdentity = identity,
                                        acceptedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L)
                                    )
                                    generatedAcceptanceText = EnrollmentAcceptanceTextCodec.encode(signed)
                                    acceptanceStatus = "Applicant acceptance signed. Transfer the FMJA1 code to the initial-owner device."
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = "Could not sign acceptance. Check that this is an approved decision addressed to this device."
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedApprovalForAcceptance.isNotBlank() && deviceIdentity != null && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingAcceptance) "Signing acceptance…" else "Sign applicant acceptance") }
                    if (generatedAcceptanceText.isNotBlank()) {
                        OutlinedTextField(
                            value = generatedAcceptanceText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Signed acceptance code (FMJA1)") },
                            minLines = 3
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedAcceptanceText))
                                acceptanceStatus = "Acceptance code copied."
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copy FMJA1 acceptance") }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("Owner: import applicant acceptance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importedAcceptanceText,
                        onValueChange = {
                            importedAcceptanceText = it.take(7000)
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Paste signed acceptance (FMJA1)") },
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
                                            "Membership finalized and saved atomically on this device."
                                        EnrollmentFinalizationOutcome.AlreadyFinalized ->
                                            "This exact acceptance was already finalized."
                                        EnrollmentFinalizationOutcome.InvalidOrUntrusted ->
                                            "Acceptance or owner trust verification failed."
                                        EnrollmentFinalizationOutcome.RequestNotPending ->
                                            "No matching pending request exists on this owner device."
                                        EnrollmentFinalizationOutcome.Conflict ->
                                            "A conflicting enrollment record already exists."
                                        EnrollmentFinalizationOutcome.StorageUnavailable ->
                                            "Could not safely finalize enrollment. Try again later."
                                        EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded ->
                                            "This owner device has no record of issuing that exact decision."
                                        EnrollmentFinalizationOutcome.OwnerDecisionMismatch ->
                                            "The acceptance names a decision this owner device did not issue."
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = "The FMJA1 code is malformed or could not be processed."
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedAcceptanceText.isNotBlank() && !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isProcessingAcceptance) "Finalizing…" else "Verify and finalize membership") }
                    acceptanceStatus?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Verify and trust a family owner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Paste the owner's FMOT1 code. Its signature proves possession of the included key only. Compare the complete fingerprint with the owner through a separate trusted channel before pinning.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = importedOwnerBundleText,
                        onValueChange = { importedOwnerBundleText = it.take(4000); ownerBundlePreview = null; ownerBundleStatus = null },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Paste owner trust bundle (FMOT1)") },
                        minLines = 3, enabled = !isPinningOwner)
                    OutlinedButton(onClick = {
                        try {
                            val decoded = InitialOwnerTrustBundleCodec.decode(importedOwnerBundleText.trim())
                            if (familySpaces.none { it.id == decoded.familySpaceId }) {
                                ownerBundlePreview = null
                                ownerBundleStatus = "This family space is not saved on this device."
                            } else {
                                ownerBundlePreview = decoded
                                ownerFingerprintConfirmation = ""
                                ownerBundleStatus = "Signature valid. Independent fingerprint comparison is still required."
                            }
                        } catch (_: Exception) {
                            ownerBundlePreview = null
                            ownerBundleStatus = "The bundle is malformed or its signature is invalid."
                        }
                    }, enabled = importedOwnerBundleText.isNotBlank() && !isPinningOwner,
                        modifier = Modifier.fillMaxWidth()) { Text("Verify owner bundle") }
                    ownerBundlePreview?.let { bundle ->
                        Text("Family ID: ${bundle.familySpaceId}", style = MaterialTheme.typography.bodySmall)
                        Text("Owner key fingerprint — compare every character:", style = MaterialTheme.typography.labelMedium)
                        Text(bundle.ownerDeviceKeyId, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = ownerFingerprintConfirmation,
                            onValueChange = { ownerFingerprintConfirmation = it.take(128) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Enter independently confirmed fingerprint") },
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
                                        InitialOwnerPinResult.PINNED -> "Owner key pinned locally."
                                        InitialOwnerPinResult.ALREADY_PINNED -> "This exact owner key is already pinned."
                                        InitialOwnerPinResult.CONFLICT -> "A different owner key is already pinned. Replacement is blocked."
                                    }
                                } catch (_: Exception) {
                                    ownerBundleStatus = "Fingerprint mismatch or local storage error."
                                } finally { isPinningOwner = false }
                            }
                        }, enabled = !isPinningOwner &&
                            ownerFingerprintConfirmation.trim().equals(bundle.ownerDeviceKeyId, ignoreCase = true),
                            modifier = Modifier.fillMaxWidth()) {
                            Text(if (isPinningOwner) "Saving…" else "Confirm fingerprint and pin owner")
                        }
                    }
                    trustedOwners.forEach { owner ->
                        Text("Pinned owner · ${owner.familySpaceId.take(12)}… · ${owner.ownerDeviceKeyId.take(16)}…",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ownerBundleStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your family spaces", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = if (familySpaces.isEmpty()) {
                            "No family spaces are saved on this device yet."
                        } else {
                            "${familySpaces.size} family space(s) saved locally on this device."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), shape = MaterialTheme.shapes.small) {
                        Text(
                            if (familySpaces.isEmpty()) "NO LOCAL SPACE" else "LOCAL ONLY",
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
                            ) { Text("Set this device as initial owner") }
                            if (deviceIdentity == null) {
                                Text("Create a device signing identity before setting an initial owner.", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(
                                "Initial owner set on this device · key ${trust.ownerDeviceKeyId.take(16)}…",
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
                    Text("Authenticated devices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val selectedSpace = familySpaces.firstOrNull { it.id == selectedFamilySpaceId }
                    Text(
                        selectedSpace?.name?.let { "Verified membership records for $it on this device." }
                            ?: "Select or create a family space to view verified membership records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedSpace != null && authenticatedDevices.isEmpty()) {
                        Text("No authenticated devices have been finalized for this family space yet.")
                    }
                    authenticatedDevices.forEach { member ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(member.role.name.replace('_', ' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Device key: ${member.deviceKeyId}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Joined: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(member.joinedAtEpochMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        "These entries are backed by verified applicant acceptance records. They are local to this installation and are not synchronized to other devices.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create a family space", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it.take(FamilySpace.MAX_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Family space name") },
                    supportingText = { Text("1–60 characters · Saved only on this device") },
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
                                snackbarHostState.showSnackbar("Family space saved on this device.")
                            }.onFailure {
                                snackbarHostState.showSnackbar("Could not create the family space. Check its name and try again.")
                            }
                        }
                    },
                    enabled = profile != null && familyName.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Create family space") }
                OutlinedButton(
                    onClick = { coroutineScope.launch { snackbarHostState.showSnackbar("Joining with an invitation is not available yet.") } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Join with an invitation") }
            }

            Card(modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Privacy by design", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    InfoRow("Platform", "Android 12 and newer")
                    InfoRow("Storage", "Family spaces saved locally")
                    InfoRow("Network", "No connection established")
                    InfoRow("Encryption", "Not configured yet")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Early preview · Local family-space storage only",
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
        Text("Local ID: ${space.id.take(8)}…", style = MaterialTheme.typography.labelSmall,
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
