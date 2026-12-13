package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.content.Context
import com.familymesh.app.R
import com.familymesh.app.ui.components.SelectedText
import com.familymesh.core.common.domain.DeviceEnrollmentRequest
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.crypto.SignedInvitationClaimTextCodec
import com.familymesh.core.identity.DeviceEnrollmentProofAcceptanceService
import com.familymesh.core.identity.DeviceEnrollmentProofSigner
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentProofAcceptanceResult
import com.familymesh.core.identity.EnrollmentProofTextCodec
import com.familymesh.core.messaging.InvitationClaimAcceptanceResult
import com.familymesh.core.messaging.InvitationClaimAcceptanceService
import com.familymesh.core.storage.LocalProfileRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import org.koin.compose.koinInject

/**
 * This device's enrollment request and the claim that travels with it.
 *
 * Both directions are manual: the applicant builds a signed request and hands
 * the code over, and the owner's device checks it. Checking a request stores
 * it and adds no membership.
 */
@Composable
fun SetupEnrollmentScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val proofAcceptanceService: DeviceEnrollmentProofAcceptanceService = koinInject()
    val claimAcceptanceService: InvitationClaimAcceptanceService = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val messageSigner: DeviceMessageSigner = koinInject()
    val profileRepository: LocalProfileRepository = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    val profile by profileRepository.profile.collectAsState(initial = null)
    val pendingRequests by proofAcceptanceService.observePendingRequests()
        .collectAsState(initial = emptyList())
    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var selectedFamilySpaceId by remember { mutableStateOf("") }
    var generatedProofText by remember { mutableStateOf("") }
    var importedProofText by remember { mutableStateOf("") }
    var proofStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingProof by remember { mutableStateOf(false) }
    var importedClaimText by remember { mutableStateOf("") }
    var claimStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingClaim by remember { mutableStateOf(false) }

    LaunchedEffect(deviceKeyManager) {
        deviceIdentity = runCatching { deviceKeyManager.getPublicIdentity() }.getOrNull()
    }
    LaunchedEffect(families) {
        if (selectedFamilySpaceId.isBlank() && families.isNotEmpty()) {
            selectedFamilySpaceId = families.first().id
        } else if (families.none { it.id == selectedFamilySpaceId }) {
            selectedFamilySpaceId = families.firstOrNull()?.id.orEmpty()
        }
    }

    SetupScreen(
        title = stringResource(R.string.setup_row_enrollment),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_proof_section)) {
                SetupRowContent {
                    Text(
                        stringResource(R.string.setup_proof_section_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (families.isEmpty()) {
                        Text(stringResource(R.string.setup_proof_create_family_first))
                    } else {
                        Text(
                            stringResource(R.string.setup_choose_family),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        families.forEach { space ->
                            OutlinedButton(
                                onClick = {
                                    selectedFamilySpaceId = space.id
                                    generatedProofText = ""
                                    proofStatus = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isProcessingProof,
                            ) {
                                SelectedText(space.name, selectedFamilySpaceId == space.id)
                            }
                        }
                        NeuButton(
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
                                                expiresAtEpochMillis = now + 15L * 60L * 1000L,
                                                displayName = profile?.displayName.orEmpty().take(40),
                                            )
                                            val proof = DeviceEnrollmentProofSigner(messageSigner)
                                                .sign(request, identity)
                                            generatedProofText = EnrollmentProofTextCodec
                                                .encode(proof, identity)
                                            proofStatus = context.getString(R.string.setup_proof_created)
                                        } catch (_: Exception) {
                                            proofStatus = context.getString(R.string.setup_proof_failed)
                                        } finally {
                                            isProcessingProof = false
                                        }
                                    }
                                }
                            },
                            enabled = deviceIdentity != null &&
                                selectedFamilySpaceId.isNotBlank() &&
                                !isProcessingProof,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    if (isProcessingProof) R.string.setup_creating_proof
                                    else R.string.setup_create_proof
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
                            minLines = 3,
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedProofText))
                                proofStatus = context.getString(R.string.setup_proof_copied)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.setup_copy_proof)) }
                    }
                }
            }

            SetupSection(stringResource(R.string.setup_receive_request)) {
                SetupRowContent {
                    OutlinedTextField(
                        value = importedProofText,
                        onValueChange = { importedProofText = it.take(6000) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_proof_paste_label)) },
                        minLines = 3,
                        enabled = !isProcessingProof,
                    )
                    OutlinedButton(
                        onClick = {
                            isProcessingProof = true
                            proofStatus = null
                            coroutineScope.launch {
                                try {
                                    val decoded = EnrollmentProofTextCodec
                                        .decode(importedProofText.trim())
                                    val localFamilyExists = families
                                        .any { it.id == decoded.proof.familySpaceId }
                                    if (!localFamilyExists) {
                                        proofStatus = context.getString(
                                            R.string.setup_proof_unknown_family
                                        )
                                    } else if (decoded.proof.requestedRole != FamilyRole.MEMBER) {
                                        proofStatus = context.getString(R.string.setup_proof_member_only)
                                    } else {
                                        when (proofAcceptanceService.accept(
                                            proof = decoded.proof,
                                            identity = decoded.identity,
                                            nowEpochMillis = System.currentTimeMillis()
                                                .coerceAtLeast(0L),
                                        )) {
                                            EnrollmentProofAcceptanceResult.Accepted ->
                                                proofStatus = context.getString(
                                                    R.string.setup_proof_accepted
                                                )
                                            EnrollmentProofAcceptanceResult.InvalidOrExpired ->
                                                proofStatus = context.getString(
                                                    R.string.setup_proof_invalid_or_expired
                                                )
                                            EnrollmentProofAcceptanceResult.ReplayDetected ->
                                                proofStatus = context.getString(
                                                    R.string.setup_proof_replay
                                                )
                                            EnrollmentProofAcceptanceResult.NonceStoreUnavailable ->
                                                proofStatus = context.getString(
                                                    R.string.setup_proof_nonce_unavailable
                                                )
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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingProof) R.string.setup_checking_proof
                                else R.string.setup_check_proof
                            )
                        )
                    }
                    proofStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (pendingRequests.isNotEmpty()) {
                SetupSection(stringResource(R.string.setup_pending_owner_review)) {
                    pendingRequests.forEach { request ->
                        SetupRowContent {
                            Text(
                                request.displayName.ifBlank {
                                    families.firstOrNull { it.id == request.familySpaceId }?.name
                                        ?: stringResource(R.string.setup_unknown_family)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                stringResource(
                                    R.string.setup_proof_request_row,
                                    roleLabel(context, request.requestedRole),
                                    request.deviceKeyId.take(16),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                stringResource(R.string.setup_proof_pending_local),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SetupSection(stringResource(R.string.setup_claim_section)) {
                SetupRowContent {
                    OutlinedTextField(
                        value = importedClaimText,
                        onValueChange = {
                            importedClaimText = it.take(20000)
                            claimStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_claim_paste_label)) },
                        minLines = 3,
                        enabled = !isProcessingClaim,
                    )
                    OutlinedButton(
                        onClick = {
                            isProcessingClaim = true
                            claimStatus = null
                            coroutineScope.launch {
                                try {
                                    val claim = SignedInvitationClaimTextCodec
                                        .decode(importedClaimText.trim())
                                    claimStatus = when (
                                        val result = claimAcceptanceService.verifyClaim(
                                            claim = claim,
                                            nowEpochMillis = System.currentTimeMillis()
                                                .coerceAtLeast(0L),
                                        )
                                    ) {
                                        is InvitationClaimAcceptanceResult.Verified ->
                                            context.getString(
                                                R.string.setup_claim_verified,
                                                result.claim.inviterDeviceKeyId.take(16),
                                            )
                                        InvitationClaimAcceptanceResult.RequestNotFound ->
                                            context.getString(
                                                R.string.setup_claim_request_not_found
                                            )
                                        InvitationClaimAcceptanceResult.InvalidClaim ->
                                            context.getString(R.string.setup_claim_invalid)
                                        InvitationClaimAcceptanceResult.InviterNotAuthorized ->
                                            context.getString(
                                                R.string.setup_claim_inviter_not_authorized
                                            )
                                        InvitationClaimAcceptanceResult.Unavailable ->
                                            context.getString(R.string.setup_claim_unavailable)
                                        InvitationClaimAcceptanceResult.ClaimNotRecorded ->
                                            context.getString(R.string.setup_claim_not_recorded)
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    claimStatus = context.getString(R.string.setup_claim_malformed)
                                } finally {
                                    isProcessingClaim = false
                                }
                            }
                        },
                        enabled = importedClaimText.isNotBlank() && !isProcessingClaim,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingClaim) R.string.setup_checking_claim
                                else R.string.setup_check_claim
                            )
                        )
                    }
                    claimStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.chat_claim_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}


/** The Persian or English label of a role, from the shared role strings. */
private fun roleLabel(context: Context, role: FamilyRole): String = when (role) {
    FamilyRole.OWNER -> context.getString(R.string.role_owner)
    FamilyRole.ADMIN -> context.getString(R.string.role_admin)
    FamilyRole.MEMBER -> context.getString(R.string.role_member)
}
