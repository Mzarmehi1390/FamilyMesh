package com.familymesh.app.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.app.ui.components.ensurePublicIdentity
import com.familymesh.app.ui.components.createSignedInvitationText
import com.familymesh.app.ui.qr.QrCodeDialog
import com.familymesh.app.ui.qr.QrScannerScreen
import com.familymesh.app.ui.setup.SetupScreen
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentAcceptanceSigner
import com.familymesh.core.identity.EnrollmentAcceptanceTextCodec
import com.familymesh.core.identity.EnrollmentDecisionOutcome
import com.familymesh.core.identity.EnrollmentDecisionTextCodec
import com.familymesh.core.identity.EnrollmentFinalizationOutcome
import com.familymesh.core.identity.EnrollmentFinalizationService
import com.familymesh.core.identity.OwnerDecisionIssuanceResult
import com.familymesh.core.identity.OwnerDecisionIssuanceService
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.messaging.FamilyPairingService
import com.familymesh.core.messaging.InvitationAcceptanceResult
import com.familymesh.core.messaging.InvitationOnboardingResult
import com.familymesh.core.messaging.InvitationOnboardingService
import com.familymesh.core.messaging.JoinCodeResult
import com.familymesh.core.messaging.ReceivedJoinCodeResult
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.NeuSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The whole membership ceremony, guided: the owner shows an invitation QR, the
 * guest scans it and shows one join code back, the owner approves and shows the
 * decision, and the guest signs the acceptance for the owner to finalize. Four
 * scans, one button per screen, no copy-paste. Every artifact is the same
 * signed text the manual screens verify; this screen only removes the hand
 * relay between them.
 */
@Composable
fun PairingScreen(onBack: () -> Unit) {
    var mode by remember { mutableStateOf<PairingMode?>(null) }
    SetupScreen(title = stringResource(R.string.pairing_title), onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (mode) {
                null -> RoleChooser(
                    onOwner = { mode = PairingMode.OWNER },
                    onGuest = { mode = PairingMode.GUEST },
                )
                PairingMode.OWNER -> OwnerFlow(
                    onRestart = { mode = null },
                )
                PairingMode.GUEST -> GuestFlow(
                    onRestart = { mode = null },
                )
            }
        }
    }
}

private enum class PairingMode { OWNER, GUEST }

@Composable
private fun RoleChooser(onOwner: () -> Unit, onGuest: () -> Unit) {
    Text(
        text = stringResource(R.string.pairing_role_title),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    NeuButton(onClick = onOwner, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.pairing_role_owner))
    }
    Text(
        text = stringResource(R.string.pairing_role_owner_sub),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    NeuButton(onClick = onGuest, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.pairing_role_guest))
    }
    Text(
        text = stringResource(R.string.pairing_role_guest_sub),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One big numbered step label, the way the guide names each move. */
@Composable
private fun StepTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun StatusText(text: String?) {
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Scan code with a readable purpose, so the user knows what to point at. */
@Composable
private fun ScanButton(label: String, onResult: (String) -> Unit) {
    var scanning by remember { mutableStateOf(false) }
    if (scanning) {
        QrScannerScreen(
            onResult = { text ->
                scanning = false
                onResult(text)
            },
            onClose = { scanning = false },
        )
        return
    }
    NeuButton(onClick = { scanning = true }, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}

// ---------------------------------------------------------------------------
// Owner: invite, scan the guest's code, approve, scan the acceptance.
// ---------------------------------------------------------------------------

private enum class OwnerStep { INVITE, RECEIVE, DECISION, FINALIZE }

@Composable
private fun OwnerFlow(onRestart: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pairing: FamilyPairingService = koinInject()
    val familySpaces: FamilySpaceRepository = koinInject()
    val invitationRepository: InvitationRepository = koinInject()
    val invitationSigner: FamilyInvitationSigner = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val decisionIssuance: OwnerDecisionIssuanceService = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val finalizationService: EnrollmentFinalizationService = koinInject()

    val families by familySpaces.observeFamilySpaces().collectAsState(initial = emptyList())
    var step by remember { mutableStateOf(OwnerStep.INVITE) }
    var invitationText by remember { mutableStateOf("") }
    var ownFingerprint by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf("") }
    var guestFingerprint by remember { mutableStateOf("") }
    var pendingRequestId by remember { mutableStateOf("") }
    var pendingFamilyId by remember { mutableStateOf("") }
    var decisionText by remember { mutableStateOf("") }
    var showQr by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (step) {
                OwnerStep.INVITE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_invite))
                    StatusText(stringResource(R.string.pairing_owner_invite_note))
                    NeuButton(
                        onClick = {
                            val family = families.firstOrNull()
                            coroutineScope.launch {
                                busy = true
                                try {
                                    val identity = deviceKeyManager.ensurePublicIdentity()
                                    if (family == null || identity == null) {
                                        status = context.getString(R.string.pairing_error_generic)
                                    } else {
                                        val artifact = createSignedInvitationText(
                                            repository = invitationRepository,
                                            signer = invitationSigner,
                                            identity = identity,
                                            familySpaceId = family.id,
                                            role = FamilyRole.MEMBER,
                                            lifetimeMillis = 24L * 60L * 60L * 1000L,
                                            nowEpochMillis = System.currentTimeMillis()
                                                .coerceAtLeast(0L),
                                        )
                                        invitationText = artifact.text
                                        ownFingerprint = artifact.invitation
                                            .inviterKeyFingerprint()
                                        status = context.getString(R.string.pairing_owner_invite_ready)
                                        step = OwnerStep.RECEIVE
                                    }
                                } catch (_: Exception) {
                                    status = context.getString(R.string.pairing_error_generic)
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy && families.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.pairing_owner_create_invite)) }
                    if (families.isEmpty()) {
                        StatusText(stringResource(R.string.pairing_owner_needs_family))
                    }
                    StatusText(status)
                }
                OwnerStep.RECEIVE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_receive))
                    NeuSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                stringResource(R.string.pairing_owner_fingerprint, ownFingerprint),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                stringResource(R.string.pairing_owner_show_fingerprint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showQr = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.qr_show)) }
                    ScanButton(stringResource(R.string.pairing_owner_scan_join)) { scanned ->
                        coroutineScope.launch {
                            busy = true
                            status = null
                            try {
                                when (val result = pairing.receiveJoinCode(
                                    joinCodeText = scanned,
                                    nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                )) {
                                    is ReceivedJoinCodeResult.Ready -> {
                                        guestName = result.displayName
                                        guestFingerprint = result.applicantKeyFingerprint
                                        pendingRequestId = result.requestId
                                        pendingFamilyId = result.familySpaceId
                                        step = OwnerStep.DECISION
                                    }
                                    ReceivedJoinCodeResult.Malformed ->
                                        status = context.getString(R.string.pairing_error_malformed)
                                    ReceivedJoinCodeResult.UnknownFamily ->
                                        status = context.getString(R.string.pairing_error_unknown_family)
                                    ReceivedJoinCodeResult.RequestInvalid ->
                                        status = context.getString(R.string.pairing_error_request)
                                    ReceivedJoinCodeResult.RequestReplay ->
                                        status = context.getString(R.string.pairing_error_replay)
                                    ReceivedJoinCodeResult.ClaimInvalid ->
                                        status = context.getString(R.string.pairing_error_claim)
                                    ReceivedJoinCodeResult.InviterNotAuthorized ->
                                        status = context.getString(R.string.pairing_error_inviter)
                                    ReceivedJoinCodeResult.ClaimNotRecorded ->
                                        status = context.getString(R.string.pairing_error_claim)
                                    ReceivedJoinCodeResult.Unavailable ->
                                        status = context.getString(R.string.pairing_error_generic)
                                }
                            } finally {
                                busy = false
                            }
                        }
                    }
                    StatusText(status)
                }
                OwnerStep.DECISION -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_confirm, guestName.ifBlank {
                        stringResource(R.string.pairing_unknown_guest)
                    }))
                    NeuSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                stringResource(
                                    R.string.pairing_guest_fingerprint_value,
                                    guestFingerprint,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                stringResource(R.string.pairing_owner_compare_guest),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                busy = true
                                try {
                                    val identity = deviceKeyManager.ensurePublicIdentity()
                                    if (identity == null) {
                                        status = context.getString(R.string.pairing_error_generic)
                                    } else {
                                        // The pending request this device holds is
                                        // authoritative; find it by ID and issue against it.
                                        val stored = finalizationRepository.findPendingRequest(
                                            pendingFamilyId,
                                            pendingRequestId,
                                        )
                                        if (stored == null) {
                                            status = context.getString(R.string.pairing_error_request)
                                        } else {
                                            // Both outcomes carry the same artifact
                                            // to show the guest; Kotlin will not
                                            // smart-cast a merged branch, so the
                                            // shared body lives in one local path.
                                            fun showDecision(text: String) {
                                                decisionText = text
                                                status = context.getString(
                                                    R.string.pairing_owner_decision_ready,
                                                )
                                                showQr = true
                                                step = OwnerStep.FINALIZE
                                            }
                                            when (
                                                val issued = decisionIssuance.issue(
                                                    request = stored,
                                                    outcome = EnrollmentDecisionOutcome.APPROVED,
                                                    decidedAtEpochMillis = System.currentTimeMillis()
                                                        .coerceAtLeast(0L),
                                                )
                                            ) {
                                                is OwnerDecisionIssuanceResult.Issued ->
                                                    showDecision(issued.decisionText)
                                                is OwnerDecisionIssuanceResult.AlreadyIssued ->
                                                    showDecision(issued.decisionText)
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    status = context.getString(
                                                        R.string.pairing_error_no_owner,
                                                    )
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    status = context.getString(R.string.pairing_error_request)
                                                else ->
                                                    status = context.getString(R.string.pairing_error_generic)
                                            }
                                        }
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    status = context.getString(R.string.pairing_error_generic)
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.pairing_owner_accept)) }
                    StatusText(status)
                }
                OwnerStep.FINALIZE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_finalize))
                    OutlinedButton(
                        onClick = { showQr = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.qr_show)) }
                    ScanButton(stringResource(R.string.pairing_owner_scan_acceptance)) { scanned ->
                        coroutineScope.launch {
                            busy = true
                            status = null
                            try {
                                val acceptance = EnrollmentAcceptanceTextCodec.decode(scanned.trim())
                                status = when (
                                    finalizationService.finalize(
                                        acceptance = acceptance,
                                        nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                    )
                                ) {
                                    EnrollmentFinalizationOutcome.Finalized ->
                                        context.getString(R.string.pairing_owner_finalized)
                                    EnrollmentFinalizationOutcome.AlreadyFinalized ->
                                        context.getString(R.string.pairing_owner_finalized)
                                    EnrollmentFinalizationOutcome.InvalidOrUntrusted ->
                                        context.getString(R.string.pairing_error_acceptance)
                                    EnrollmentFinalizationOutcome.RequestNotPending ->
                                        context.getString(R.string.pairing_error_request)
                                    EnrollmentFinalizationOutcome.Conflict ->
                                        context.getString(R.string.pairing_error_generic)
                                    EnrollmentFinalizationOutcome.StorageUnavailable ->
                                        context.getString(R.string.pairing_error_generic)
                                    EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded ->
                                        context.getString(R.string.pairing_error_generic)
                                    EnrollmentFinalizationOutcome.OwnerDecisionMismatch ->
                                        context.getString(R.string.pairing_error_generic)
                                    EnrollmentFinalizationOutcome.InvitationBindingMismatch ->
                                        context.getString(R.string.pairing_error_claim)
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                status = context.getString(R.string.pairing_error_malformed)
                            } finally {
                                busy = false
                            }
                        }
                    }
                    StatusText(status)
                }
            }
            OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.pairing_change_role))
            }
        }
    }
    if (showQr) {
        val text = when (step) {
            OwnerStep.RECEIVE, OwnerStep.INVITE -> invitationText
            else -> decisionText
        }
        if (text.isNotBlank()) {
            QrCodeDialog(text = text, onDismiss = { showQr = false })
        }
    }
}

// ---------------------------------------------------------------------------
// Guest: scan the invitation, confirm it, show one join code, accept.
// ---------------------------------------------------------------------------

private enum class GuestStep { SCAN_INVITE, CONFIRM, SHOW_CODE, ACCEPT }

@Composable
private fun GuestFlow(onRestart: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val onboarding: InvitationOnboardingService = koinInject()
    val pairing: FamilyPairingService = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val messageSigner: DeviceMessageSigner = koinInject()
    val profileRepository: com.familymesh.core.storage.LocalProfileRepository = koinInject()

    var step by remember { mutableStateOf(GuestStep.SCAN_INVITE) }
    var invitationText by remember { mutableStateOf("") }
    var inviterFingerprint by remember { mutableStateOf("") }
    var familySpaceId by remember { mutableStateOf("") }
    var invitationId by remember { mutableStateOf("") }
    var joinCodeText by remember { mutableStateOf("") }
    var acceptanceText by remember { mutableStateOf("") }
    var showQr by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (step) {
            GuestStep.SCAN_INVITE -> {
                StepTitle(stringResource(R.string.pairing_guest_step_scan))
                StatusText(stringResource(R.string.pairing_guest_scan_note))
                ScanButton(stringResource(R.string.qr_scan)) { scanned ->
                    coroutineScope.launch {
                        busy = true
                        status = null
                        try {
                            val inspected = onboarding.inspect(
                                text = scanned,
                                nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                            )
                            val accepted = inspected as? InvitationAcceptanceResult.Accepted
                            if (accepted == null) {
                                status = context.getString(R.string.pairing_error_invitation)
                            } else {
                                invitationText = scanned.trim()
                                inviterFingerprint = accepted.inviterKeyFingerprint
                                familySpaceId = accepted.invitation.familySpaceId
                                invitationId = accepted.invitation.id
                                status = null
                                step = GuestStep.CONFIRM
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            status = context.getString(R.string.pairing_error_invitation)
                        } finally {
                            busy = false
                        }
                    }
                }
                StatusText(status)
            }
            GuestStep.CONFIRM -> {
                StepTitle(stringResource(R.string.pairing_guest_step_confirm))
                NeuSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(
                                R.string.pairing_guest_fingerprint_value,
                                inviterFingerprint,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            stringResource(R.string.pairing_guest_compare),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                NeuButton(
                    onClick = {
                        coroutineScope.launch {
                            busy = true
                            try {
                                when (
                                    onboarding.confirmAndStore(
                                        text = invitationText,
                                        confirmedFingerprint = inviterFingerprint,
                                        nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                    )
                                ) {
                                    is InvitationOnboardingResult.Stored -> {
                                        status = context.getString(R.string.pairing_guest_stored)
                                        step = GuestStep.SHOW_CODE
                                    }
                                    else -> status = context.getString(R.string.pairing_error_generic)
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.pairing_guest_confirm)) }
                StatusText(status)
            }
            GuestStep.SHOW_CODE -> {
                StepTitle(stringResource(R.string.pairing_guest_step_code))
                NeuButton(
                    onClick = {
                        coroutineScope.launch {
                            busy = true
                            try {
                                val identity = deviceKeyManager.ensurePublicIdentity()
                                if (identity == null) {
                                    status = context.getString(R.string.pairing_error_generic)
                                } else {
                                    val name = profileRepository.profile.first().displayName
                                    when (
                                        val built = pairing.buildJoinCode(
                                            familySpaceId = familySpaceId,
                                            invitationId = invitationId,
                                            displayName = name,
                                            applicantIdentity = identity,
                                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                                        )
                                    ) {
                                        is JoinCodeResult.Built -> {
                                            joinCodeText = built.joinCodeText
                                            status = context.getString(R.string.pairing_guest_code_ready)
                                            showQr = true
                                            step = GuestStep.ACCEPT
                                        }
                                        else -> status = context.getString(R.string.pairing_error_generic)
                                    }
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy && joinCodeText.isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.pairing_guest_build_code)) }
                OutlinedButton(
                    onClick = { showQr = true },
                    enabled = joinCodeText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.qr_show)) }
                StatusText(status)
            }
            GuestStep.ACCEPT -> {
                StepTitle(stringResource(R.string.pairing_guest_step_accept))
                OutlinedButton(
                    onClick = { showQr = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.qr_show)) }
                ScanButton(stringResource(R.string.pairing_guest_scan_decision)) { scanned ->
                    coroutineScope.launch {
                        busy = true
                        status = null
                        try {
                            val decision = EnrollmentDecisionTextCodec.decode(scanned.trim())
                            val identity = deviceKeyManager.ensurePublicIdentity()
                            if (identity == null) {
                                status = context.getString(R.string.pairing_error_generic)
                            } else {
                                val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                                    decision = decision,
                                    applicantIdentity = identity,
                                    acceptedAtEpochMillis = System.currentTimeMillis()
                                        .coerceAtLeast(0L),
                                )
                                acceptanceText = EnrollmentAcceptanceTextCodec.encode(signed)
                                status = context.getString(R.string.pairing_guest_acceptance_ready)
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            status = context.getString(R.string.pairing_error_decision)
                        } finally {
                            busy = false
                        }
                    }
                }
                if (acceptanceText.isNotBlank()) {
                    StatusText(stringResource(R.string.pairing_guest_done))
                }
                StatusText(status)
            }
        }
        OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.pairing_change_role))
        }
    }
    if (showQr) {
        val text = when (step) {
            GuestStep.SHOW_CODE, GuestStep.ACCEPT -> joinCodeText.ifBlank { acceptanceText }
            else -> ""
        }
        if (text.isNotBlank()) {
            QrCodeDialog(text = text, onDismiss = { showQr = false })
        }
    }
}
