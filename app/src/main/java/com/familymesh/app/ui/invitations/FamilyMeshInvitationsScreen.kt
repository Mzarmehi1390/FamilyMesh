package com.familymesh.app.ui.invitations

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.familymesh.app.R
import com.familymesh.app.ui.components.MeshTopBar
import com.familymesh.app.ui.components.SelectedText
import com.familymesh.app.ui.qr.QrCodeDialog
import com.familymesh.app.ui.qr.QrScannerScreen
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.InvitationLifecyclePolicy
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.invitation.InvitationState
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.EnrollmentProofTextCodec
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.messaging.InvitationAcceptanceResult
import com.familymesh.core.messaging.InvitationClaimIssuanceResult
import com.familymesh.core.messaging.InvitationClaimIssuanceService
import com.familymesh.core.messaging.InvitationOnboardingResult
import com.familymesh.core.messaging.InvitationOnboardingService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Creates, shares, and revokes signed invitations for one family space.
 *
 * An invitation is a bearer offer: the screen says so explicitly, keeps the
 * lifetime inside the accepted bound, and never claims that redeeming one
 * enrolls a device. Redemption on another device is a separate flow that is
 * not implemented yet.
 */
@Composable
fun FamilyMeshInvitationsScreen(onBack: () -> Unit) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val invitationRepository: InvitationRepository = koinInject()
    val invitationSigner: FamilyInvitationSigner = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val onboardingService: InvitationOnboardingService = koinInject()
    val receivedInvitations: ReceivedInvitationRepository = koinInject()
    val claimIssuanceService: InvitationClaimIssuanceService = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    var familySpaceId by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(FamilyRole.MEMBER) }
    var lifetimeHours by remember { mutableStateOf(24) }
    var status by remember { mutableStateOf<String?>(null) }
    var lastText by remember { mutableStateOf("") }
    var importedInvitationText by remember { mutableStateOf("") }
    var inspectedInvitation by remember { mutableStateOf<InvitationAcceptanceResult?>(null) }
    var confirmedFingerprint by remember { mutableStateOf("") }
    var receivedStatus by remember { mutableStateOf<String?>(null) }
    var enrollmentRequestCode by remember { mutableStateOf("") }
    var claimText by remember { mutableStateOf("") }
    var claimStatus by remember { mutableStateOf<String?>(null) }
    val received by receivedInvitations.observeReceivedInvitations()
        .collectAsState(initial = emptyList())
    var qrDialogText by remember { mutableStateOf<String?>(null) }
    var scanTarget by remember { mutableStateOf<ScanTarget?>(null) }
    if (scanTarget != null) {
        // The scan takes the whole screen: the first pairing code the lens
        // reads fills the field it belongs to, and the user still presses the
        // inspect and confirm buttons, so the fingerprint check stays in view.
        scanTarget?.let { target ->
            QrScannerScreen(
                onResult = { text ->
                    when (target) {
                        ScanTarget.INVITATION -> importedInvitationText = text
                        ScanTarget.REQUEST -> enrollmentRequestCode = text
                    }
                    scanTarget = null
                },
                onClose = { scanTarget = null },
            )
        }
        return
    }

    LaunchedEffect(families) {
        if (familySpaceId.isBlank() && families.isNotEmpty()) {
            familySpaceId = families.first().id
        }
    }

    val invitationsFlow = remember(familySpaceId) {
        if (familySpaceId.isBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList<FamilyInvitation>())
        } else {
            invitationRepository.observeInvitations(familySpaceId)
        }
    }
    val invitations by invitationsFlow.collectAsState(initial = emptyList())
    // Re-read the clock every thirty seconds, so an invitation that expires while
    // this screen is open turns to "expired" without waiting for the list to change.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    LaunchedEffect(invitations) { now = System.currentTimeMillis() }

    Scaffold(
        topBar = {
            MeshTopBar(
                title = stringResource(R.string.invitations_title),
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.family), fontWeight = FontWeight.SemiBold)
            if (families.isEmpty()) {
                Text(stringResource(R.string.create_family_first))
            }
            families.forEach { family ->
                OutlinedButton(
                    onClick = { familySpaceId = family.id },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    SelectedText(family.name, family.id == familySpaceId)
                }
            }

            Text(stringResource(R.string.proposed_role), fontWeight = FontWeight.SemiBold)
            FamilyRole.entries.forEach { candidate ->
                OutlinedButton(
                    onClick = { role = candidate },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    SelectedText(roleLabel(candidate), candidate == role)
                }
            }

            Text(stringResource(R.string.lifetime), fontWeight = FontWeight.SemiBold)
            listOf(1, 24, 168).forEach { hours ->
                OutlinedButton(
                    onClick = { lifetimeHours = hours },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    SelectedText(
                        stringResource(R.string.lifetime_hours, hours),
                        hours == lifetimeHours,
                    )
                }
            }

            NeuButton(
                onClick = {
                    if (familySpaceId.isBlank()) {
                        status = context.getString(R.string.choose_family_first)
                    } else {
                        scope.launch {
                            try {
                                val identity = deviceKeyManager.getPublicIdentity()
                                if (identity == null) {
                                    status = context.getString(R.string.no_device_identity)
                                    return@launch
                                }
                                val createdAt = System.currentTimeMillis()
                                val invitation = invitationRepository.createInvitation(
                                    familySpaceId = familySpaceId,
                                    role = role,
                                    createdAtEpochMillis = createdAt,
                                    expiresAtEpochMillis = createdAt + lifetimeHours * 60L * 60L * 1000L,
                                )
                                val signed = invitationSigner.sign(invitation, identity)
                                lastText = SignedFamilyInvitationTextCodec.encode(signed)
                                status = context.getString(
                                    R.string.invitation_created,
                                    signed.inviterKeyFingerprint().take(16),
                                )
                            } catch (_: Exception) {
                                status = context.getString(R.string.invitation_create_failed)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.create_invitation)) }
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            if (lastText.isNotEmpty()) {
                Text(lastText, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(lastText))
                        status = context.getString(R.string.invitation_copied)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.copy_invitation)) }
                OutlinedButton(
                    onClick = { qrDialogText = lastText },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.qr_show)) }
                Text(
                    text = stringResource(R.string.invitation_is_bearer),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text(stringResource(R.string.family_invitations), fontWeight = FontWeight.SemiBold)
            if (invitations.isEmpty()) {
                Text(stringResource(R.string.no_invitations))
            }
            invitations.forEach { invitation ->
                InvitationRow(
                    invitation = invitation,
                    nowEpochMillis = now,
                    onRevoke = {
                        scope.launch {
                            val revoked = invitationRepository.revokeInvitation(
                                invitationId = invitation.id,
                                nowEpochMillis = System.currentTimeMillis(),
                            )
                            status = if (revoked) {
                                context.getString(R.string.invitation_revoked)
                            } else {
                                context.getString(R.string.invitation_not_revocable)
                            }
                        }
                    },
                )
            }

            Text(stringResource(R.string.receive_invitation), fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = importedInvitationText,
                onValueChange = {
                    importedInvitationText = it
                    inspectedInvitation = null
                },
                label = { Text(stringResource(R.string.invitation_text_label)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = { scanTarget = ScanTarget.INVITATION },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.qr_scan)) }
            OutlinedButton(
                onClick = {
                    inspectedInvitation = onboardingService.inspect(
                        text = importedInvitationText,
                        nowEpochMillis = System.currentTimeMillis(),
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.inspect_invitation)) }

            val inspected = inspectedInvitation
            if (inspected is InvitationAcceptanceResult.Accepted) {
                Text(stringResource(R.string.inspected_family, shortId(inspected.invitation.familySpaceId)))
                Text(stringResource(R.string.inspected_role, roleLabel(inspected.invitation.role)))
                Text(stringResource(R.string.inviter_fingerprint))
                Text(inspected.inviterKeyFingerprint, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = stringResource(R.string.compare_fingerprint),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = confirmedFingerprint,
                    onValueChange = { confirmedFingerprint = it },
                    label = { Text(stringResource(R.string.confirmed_fingerprint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                NeuButton(
                    onClick = {
                        scope.launch {
                            val result = onboardingService.confirmAndStore(
                                text = importedInvitationText,
                                confirmedFingerprint = confirmedFingerprint,
                                nowEpochMillis = System.currentTimeMillis(),
                            )
                            receivedStatus = when (result) {
                                is InvitationOnboardingResult.Stored ->
                                    context.getString(R.string.invitation_stored)
                                InvitationOnboardingResult.FingerprintMismatch ->
                                    context.getString(R.string.fingerprint_mismatch)
                                InvitationOnboardingResult.Conflict ->
                                    context.getString(R.string.invitation_record_conflict)
                                is InvitationOnboardingResult.Refused ->
                                    context.getString(
                                        R.string.invitation_refused,
                                        inspectionLabel(context, result.result),
                                    )
                            }
                            if (result is InvitationOnboardingResult.Stored) {
                                importedInvitationText = ""
                                confirmedFingerprint = ""
                                inspectedInvitation = null
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.confirm_and_store)) }
            } else if (inspected != null) {
                Text(
                    text = inspectionLabel(context, inspected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            receivedStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            Text(stringResource(R.string.claim_section), fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = enrollmentRequestCode,
                onValueChange = {
                    enrollmentRequestCode = it
                    claimText = ""
                    claimStatus = null
                },
                label = { Text(stringResource(R.string.enrollment_request_code)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )
            OutlinedButton(
                onClick = { scanTarget = ScanTarget.REQUEST },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.qr_scan)) }
            Text(
                text = stringResource(R.string.claim_explanation),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(stringResource(R.string.received_invitations), fontWeight = FontWeight.SemiBold)
            if (received.isEmpty()) {
                Text(stringResource(R.string.no_received_invitation))
            }
            received.forEach { invitation ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("${roleLabel(invitation.role)} • ${shortId(invitation.familySpaceId)}")
                        Text(
                            text = stringResource(
                                R.string.fingerprint_short,
                                invitation.inviterKeyFingerprint.take(16),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        val decoded = EnrollmentProofTextCodec.decode(
                                            enrollmentRequestCode.trim()
                                        )
                                        val identity = deviceKeyManager.getPublicIdentity()
                                        if (identity == null || decoded.identity.keyId != identity.keyId) {
                                            claimStatus = context.getString(R.string.claim_not_this_device)
                                            return@launch
                                        }
                                        claimStatus = when (
                                            val issued = claimIssuanceService.issue(
                                                familySpaceId = invitation.familySpaceId,
                                                invitationId = invitation.invitationId,
                                                requestId = decoded.proof.requestId,
                                                applicantIdentity = identity,
                                                nowEpochMillis = System.currentTimeMillis(),
                                            )
                                        ) {
                                            is InvitationClaimIssuanceResult.Issued -> {
                                                claimText = issued.claimText
                                                context.getString(R.string.claim_created)
                                            }
                                            InvitationClaimIssuanceResult.RequestNotSpecified ->
                                                context.getString(R.string.claim_request_missing)
                                            InvitationClaimIssuanceResult.InvitationNotConfirmed ->
                                                context.getString(R.string.claim_invitation_not_confirmed)
                                            InvitationClaimIssuanceResult.InvitationTextMissing ->
                                                context.getString(R.string.claim_invitation_text_missing)
                                            InvitationClaimIssuanceResult.MalformedInvitation ->
                                                context.getString(R.string.claim_malformed)
                                            InvitationClaimIssuanceResult.ConfirmedInvitationMismatch ->
                                                context.getString(R.string.claim_mismatch)
                                            InvitationClaimIssuanceResult.InvitationExpired ->
                                                context.getString(R.string.claim_expired)
                                            InvitationClaimIssuanceResult.Unavailable ->
                                                context.getString(R.string.claim_unavailable)
                                        }
                                    } catch (_: Exception) {
                                        claimStatus = context.getString(R.string.claim_code_unreadable)
                                    }
                                }
                            },
                            enabled = enrollmentRequestCode.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.create_claim)) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val deleted = receivedInvitations.deleteReceivedInvitation(
                                        familySpaceId = invitation.familySpaceId,
                                        invitationId = invitation.invitationId,
                                    )
                                    receivedStatus = if (deleted) {
                                        context.getString(R.string.received_deleted)
                                    } else {
                                        context.getString(R.string.delete_failed)
                                    }
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.delete)) }
                    }
                }
            }
            claimStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (claimText.isNotEmpty()) {
                Text(claimText, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(claimText))
                        claimStatus = context.getString(R.string.claim_copied)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.copy_claim)) }
                OutlinedButton(
                    onClick = { qrDialogText = claimText },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.qr_show)) }
            }
        }
    }
    qrDialogText?.let { text ->
        QrCodeDialog(text = text, onDismiss = { qrDialogText = null })
    }
}

/** Which field a scanned pairing code fills. */
private enum class ScanTarget {
    INVITATION,
    REQUEST,
}

@Composable
private fun InvitationRow(
    invitation: FamilyInvitation,
    nowEpochMillis: Long,
    onRevoke: () -> Unit,
) {
    val state = InvitationLifecyclePolicy.effectiveState(invitation, nowEpochMillis)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("${roleLabel(invitation.role)} • ${stateLabel(state)}")
            Text(
                text = stringResource(R.string.invitation_id_row, shortId(invitation.id)),
                style = MaterialTheme.typography.bodySmall,
            )
            if (state == InvitationState.PENDING) {
                OutlinedButton(
                    onClick = onRevoke,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.revoke)) }
            }
        }
    }
}

private fun shortId(value: String): String =
    if (value.length <= 8) value else value.take(8) + "…"

@Composable
private fun roleLabel(role: FamilyRole): String = stringResource(
    when (role) {
        FamilyRole.OWNER -> R.string.role_owner
        FamilyRole.ADMIN -> R.string.role_admin
        FamilyRole.MEMBER -> R.string.role_member
    }
)

@Composable
private fun stateLabel(state: InvitationState): String = stringResource(
    when (state) {
        InvitationState.PENDING -> R.string.invitation_state_pending
        InvitationState.REDEEMED -> R.string.invitation_state_redeemed
        InvitationState.REVOKED -> R.string.invitation_state_revoked
        InvitationState.EXPIRED -> R.string.invitation_state_expired
    }
)


/** Why an inspected invitation was refused, as a sentence instead of a type name. */
private fun inspectionLabel(context: Context, result: InvitationAcceptanceResult): String =
    context.getString(
        when (result) {
            is InvitationAcceptanceResult.Accepted -> R.string.inspection_accepted
            InvitationAcceptanceResult.InvalidText -> R.string.inspection_invalid_text
            InvitationAcceptanceResult.AuthenticationFailed -> R.string.inspection_authentication_failed
            InvitationAcceptanceResult.OtherFamily -> R.string.inspection_other_family
            InvitationAcceptanceResult.Expired -> R.string.inspection_expired
            InvitationAcceptanceResult.Revoked -> R.string.inspection_revoked
            InvitationAcceptanceResult.AlreadyRedeemed -> R.string.inspection_already_redeemed
        }
    )
