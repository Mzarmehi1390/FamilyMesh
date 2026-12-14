package com.familymesh.app.ui.pairing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.app.mesh.MeshRuntime
import com.familymesh.app.ui.components.createSignedInvitationText
import com.familymesh.app.ui.components.ensurePublicIdentity
import com.familymesh.app.ui.qr.QrCodeDialog
import com.familymesh.app.ui.qr.QrScannerScreen
import com.familymesh.app.ui.setup.SetupScreen
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.NeuSurface
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.EnrollmentAcceptanceSigner
import com.familymesh.core.identity.EnrollmentAcceptanceTextCodec
import com.familymesh.core.identity.EnrollmentDecisionOutcome
import com.familymesh.core.identity.EnrollmentDecisionTextCodec
import com.familymesh.core.identity.EnrollmentFinalizationOutcome
import com.familymesh.core.identity.EnrollmentFinalizationService
import com.familymesh.core.identity.OwnerDecisionIssuanceResult
import com.familymesh.core.identity.OwnerDecisionIssuanceService
import com.familymesh.core.messaging.FamilyPairingService
import com.familymesh.core.messaging.InvitationAcceptanceResult
import com.familymesh.core.messaging.InvitationOnboardingResult
import com.familymesh.core.messaging.InvitationOnboardingService
import com.familymesh.core.messaging.JoinCodeResult
import com.familymesh.core.messaging.ReceivedJoinCodeResult
import com.familymesh.core.storage.LocalProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The whole membership ceremony in one move: the owner shows the invitation
 * QR once, the guest scans it once, and from then on the two phones talk to
 * each other over the running mesh — the guest's signed request, the owner's
 * one-tap decision, and the guest's signed acceptance all travel on the radio
 * (ADR 0042). One scan on each side, one tap on the owner, nothing to copy.
 */
@Composable
fun PairingScreen(onBack: () -> Unit) {
    var mode by remember { mutableStateOf<PairingMode?>(null) }
    BackHandler {
        if (mode != null) {
            mode = null
        } else {
            onBack()
        }
    }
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
                PairingMode.OWNER -> OwnerFlow()
                PairingMode.GUEST -> GuestFlow()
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

/** One big step label, the way the guide names each move. */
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

private const val ARTIFACT_SEND_RETRIES = 40
private const val ARTIFACT_SEND_RETRY_MILLIS = 500L

// ---------------------------------------------------------------------------
// Owner: show the invite QR once, confirm with one tap, done.
// ---------------------------------------------------------------------------

private enum class OwnerStep { CREATE_INVITE, WAIT_REQUEST, CONFIRM, WAIT_ACCEPTANCE, DONE }

@Composable
private fun OwnerFlow() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val runtime: MeshRuntime = koinInject()
    val pairing: FamilyPairingService = koinInject()
    val familySpaces: FamilySpaceRepository = koinInject()
    val invitationRepository: InvitationRepository = koinInject()
    val invitationSigner: FamilyInvitationSigner = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val decisionIssuance: OwnerDecisionIssuanceService = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val finalizationService: EnrollmentFinalizationService = koinInject()

    val families by familySpaces.observeFamilySpaces().collectAsState(initial = emptyList())
    var step by remember { mutableStateOf(OwnerStep.CREATE_INVITE) }
    var invitationText by remember { mutableStateOf("") }
    var showInviteDialog by remember { mutableStateOf(false) }
    var guestName by remember { mutableStateOf("") }
    var guestFingerprint by remember { mutableStateOf("") }
    var pendingRequestId by remember { mutableStateOf("") }
    var pendingFamilyId by remember { mutableStateOf("") }
    var applicantKeyId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // The radio is already up from app start; this only makes sure.
        runtime.start()
        runtime.pairingMessages.collect { artifact ->
            if (artifact.text.startsWith("FMJOIN1.") && step == OwnerStep.WAIT_REQUEST) {
                busy = true
                try {
                    when (
                        val result = pairing.receiveJoinCode(
                            joinCodeText = artifact.text,
                            nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                        )
                    ) {
                        is ReceivedJoinCodeResult.Ready -> {
                            guestName = result.displayName
                            guestFingerprint = result.applicantKeyFingerprint
                            pendingRequestId = result.requestId
                            pendingFamilyId = result.familySpaceId
                            status = null
                            step = OwnerStep.CONFIRM
                        }
                        else -> status = context.getString(R.string.pairing_error_request)
                    }
                } finally {
                    busy = false
                }
            }
            if (artifact.text.startsWith("FMJA1.") && step == OwnerStep.WAIT_ACCEPTANCE) {
                try {
                    val acceptance = EnrollmentAcceptanceTextCodec.decode(artifact.text)
                    val outcome = finalizationService.finalize(
                        acceptance = acceptance,
                        nowEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                    )
                    if (outcome == EnrollmentFinalizationOutcome.Finalized ||
                        outcome == EnrollmentFinalizationOutcome.AlreadyFinalized
                    ) {
                        status = context.getString(R.string.pairing_owner_finished)
                        step = OwnerStep.DONE
                    } else {
                        status = context.getString(R.string.pairing_error_acceptance)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = context.getString(R.string.pairing_error_acceptance)
                }
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (step) {
                OwnerStep.CREATE_INVITE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_invite))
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
                                            nowEpochMillis = System.currentTimeMillis(),
                                        )
                                        invitationText = artifact.text
                                        step = OwnerStep.WAIT_REQUEST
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
                OwnerStep.WAIT_REQUEST -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_invite))
                    StatusText(stringResource(R.string.pairing_owner_waiting))
                    OutlinedButton(
                        onClick = { showInviteDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.qr_show)) }
                    StatusText(status)
                }
                OwnerStep.CONFIRM -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_confirm, guestName))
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
                        }
                    }
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                busy = true
                                try {
                                    val stored = finalizationRepository.findPendingRequest(
                                        pendingFamilyId,
                                        pendingRequestId,
                                    )
                                    if (stored == null) {
                                        status = context.getString(R.string.pairing_error_request)
                                    } else {
                                        applicantKeyId = stored.deviceKeyId
                                        val issued = decisionIssuance.issue(
                                            request = stored,
                                            outcome = EnrollmentDecisionOutcome.APPROVED,
                                            decidedAtEpochMillis = System.currentTimeMillis()
                                                .coerceAtLeast(0L),
                                        )
                                        val decisionText = when (issued) {
                                            is OwnerDecisionIssuanceResult.Issued -> issued.decisionText
                                            is OwnerDecisionIssuanceResult.AlreadyIssued -> issued.decisionText
                                            else -> null
                                        }
                                        if (decisionText == null) {
                                            status = context.getString(R.string.pairing_error_generic)
                                        } else {
                                            var sent = false
                                            repeat(ARTIFACT_SEND_RETRIES) {
                                                if (runtime.sendPairingArtifact(
                                                        applicantKeyId,
                                                        decisionText,
                                                    )
                                                ) {
                                                    sent = true
                                                    return@repeat
                                                }
                                                delay(ARTIFACT_SEND_RETRY_MILLIS)
                                            }
                                            if (sent) {
                                                status = context.getString(R.string.pairing_owner_sent)
                                                step = OwnerStep.WAIT_ACCEPTANCE
                                            } else {
                                                status =
                                                    context.getString(R.string.pairing_error_generic)
                                            }
                                        }
                                    }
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
                OwnerStep.WAIT_ACCEPTANCE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_finalize))
                    StatusText(stringResource(R.string.pairing_owner_sent))
                    StatusText(status)
                }
                OwnerStep.DONE -> {
                    StepTitle(stringResource(R.string.pairing_owner_finished))
                    StatusText(status)
                }
            }
            OutlinedButton(
                onClick = {
                    step = OwnerStep.CREATE_INVITE
                    status = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.pairing_change_role)) }
        }
    }
    if (showInviteDialog && invitationText.isNotBlank()) {
        QrCodeDialog(text = invitationText, onDismiss = { showInviteDialog = false })
    }
}

// ---------------------------------------------------------------------------
// Guest: scan the invite once; the request flies to the owner on the radio.
// ---------------------------------------------------------------------------

private enum class GuestStep { SCAN, WAIT_DECISION, DONE }

@Composable
private fun GuestFlow() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val runtime: MeshRuntime = koinInject()
    val onboarding: InvitationOnboardingService = koinInject()
    val pairing: FamilyPairingService = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val messageSigner: DeviceMessageSigner = koinInject()
    val profileRepository: LocalProfileRepository = koinInject()
    val receivedInvitations: ReceivedInvitationRepository = koinInject()

    var step by remember { mutableStateOf(GuestStep.SCAN) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runtime.pairingMessages.collect { artifact ->
            if (artifact.text.startsWith("FMOD1.") && step == GuestStep.WAIT_DECISION) {
                try {
                    val decision = EnrollmentDecisionTextCodec.decode(artifact.text)
                    val identity = deviceKeyManager.ensurePublicIdentity()
                    if (identity == null) {
                        status = context.getString(R.string.pairing_error_generic)
                        return@collect
                    }
                    val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                        decision = decision,
                        applicantIdentity = identity,
                        acceptedAtEpochMillis = System.currentTimeMillis().coerceAtLeast(0L),
                    )
                    val acceptanceText = EnrollmentAcceptanceTextCodec.encode(signed)
                    var sent = false
                    repeat(ARTIFACT_SEND_RETRIES) {
                        if (runtime.sendPairingArtifact(artifact.senderDeviceKeyId, acceptanceText)) {
                            sent = true
                            return@repeat
                        }
                        delay(ARTIFACT_SEND_RETRY_MILLIS)
                    }
                    if (sent) {
                        status = context.getString(R.string.pairing_guest_joined)
                        step = GuestStep.DONE
                    } else {
                        status = context.getString(R.string.pairing_error_generic)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = context.getString(R.string.pairing_error_decision)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (step) {
            GuestStep.SCAN -> {
                StepTitle(stringResource(R.string.pairing_guest_step_scan))
                StatusText(stringResource(R.string.pairing_guest_scan_note))
                ScanButton(stringResource(R.string.qr_scan)) { scanned ->
                    coroutineScope.launch {
                        busy = true
                        status = context.getString(R.string.pairing_guest_sending)
                        try {
                            val now = System.currentTimeMillis().coerceAtLeast(0L)
                            val accepted = onboarding.inspect(
                                text = scanned,
                                nowEpochMillis = now,
                            ) as? InvitationAcceptanceResult.Accepted
                            if (accepted == null) {
                                status = context.getString(R.string.pairing_error_invitation)
                                return@launch
                            }
                            when (
                                onboarding.confirmAndStore(
                                    text = scanned,
                                    confirmedFingerprint = accepted.inviterKeyFingerprint,
                                    nowEpochMillis = now,
                                )
                            ) {
                                is InvitationOnboardingResult.Stored -> Unit
                                else -> {
                                    status = context.getString(R.string.pairing_error_generic)
                                    return@launch
                                }
                            }
                            val familySpaceId = accepted.invitation.familySpaceId
                            val invitationId = accepted.invitation.id
                            val inviterDeviceKeyId = receivedInvitations.findReceivedInvitation(
                                familySpaceId,
                                invitationId,
                            )?.inviterDeviceKeyId
                            if (inviterDeviceKeyId.isNullOrBlank()) {
                                status = context.getString(R.string.pairing_error_generic)
                                return@launch
                            }
                            val identity = deviceKeyManager.ensurePublicIdentity()
                            val name = profileRepository.profile.first().displayName
                            if (identity == null) {
                                status = context.getString(R.string.pairing_error_generic)
                                return@launch
                            }
                            val built = pairing.buildJoinCode(
                                familySpaceId = familySpaceId,
                                invitationId = invitationId,
                                displayName = name,
                                applicantIdentity = identity,
                                nowEpochMillis = now,
                            ) as? JoinCodeResult.Built
                            val joinCodeText = built?.joinCodeText
                            if (joinCodeText.isNullOrBlank()) {
                                status = context.getString(R.string.pairing_error_generic)
                                return@launch
                            }
                            // The link takes a few seconds to come up; keep
                            // trying until the request actually leaves.
                            runtime.start()
                            var sent = false
                            repeat(ARTIFACT_SEND_RETRIES) {
                                if (runtime.sendPairingArtifact(inviterDeviceKeyId, joinCodeText)) {
                                    sent = true
                                    return@repeat
                                }
                                delay(ARTIFACT_SEND_RETRY_MILLIS)
                            }
                            if (sent) {
                                status = context.getString(R.string.pairing_guest_sent)
                                step = GuestStep.WAIT_DECISION
                            } else {
                                status = context.getString(R.string.pairing_error_generic)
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
            GuestStep.WAIT_DECISION -> {
                StepTitle(stringResource(R.string.pairing_guest_step_accept))
                StatusText(stringResource(R.string.pairing_guest_sent))
                StatusText(status)
            }
            GuestStep.DONE -> {
                StepTitle(stringResource(R.string.pairing_guest_joined))
                StatusText(status)
            }
        }
        OutlinedButton(
            onClick = {
                step = GuestStep.SCAN
                status = null
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.pairing_change_role)) }
    }
}
