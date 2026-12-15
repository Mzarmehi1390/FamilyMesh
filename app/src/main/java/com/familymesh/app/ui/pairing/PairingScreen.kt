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
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.designsystem.NeuButton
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
 * The whole membership ceremony in ONE scan, with no other step (ADR 0042):
 * a device with a pinned family shows its invitation QR and accepts any guest
 * whose signed request verifies against that invitation — the freshly signed
 * invitation itself is the approval. A device without one scans that QR, and
 * everything else (request, decision, acceptance, finalization) travels over
 * the running radio on its own.
 */
@Composable
fun PairingScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    // The screen IS the role: no chooser. A device that holds the family's
    // pinned owner invites; every other device joins. Both states read the
    // same persisted facts, so the choice is never asked again.
    val familySpaces: FamilySpaceRepository = koinInject()
    val pins: InitialOwnerPinRepository = koinInject()
    val families by familySpaces.observeFamilySpaces().collectAsState(initial = emptyList())
    val trustedOwners by pins.observeTrustedOwners().collectAsState(initial = emptyList())
    // Both lists start at their empty defaults; the join screen waits for the
    // persisted values to arrive instead of flashing before the choice.
    val appearance: com.familymesh.core.common.domain.AppearanceSettings = koinInject()
    val onboardingDone by appearance.observeOnboardingDone().collectAsState(initial = null)
    val familiesLoaded = families.isNotEmpty() || onboardingDone != null
    val isOwner = trustedOwners.any { owner -> families.any { it.id == owner.familySpaceId } }
    SetupScreen(title = stringResource(R.string.pairing_title), onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isOwner) {
                OwnerFlow()
            } else if (familiesLoaded) {
                GuestFlow()
            }
        }
    }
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

private const val ARTIFACT_SEND_RETRIES = 120
private const val ARTIFACT_SEND_RETRY_MILLIS = 500L

// ---------------------------------------------------------------------------
// Owner: create the invite, show the QR, accept the guest automatically.
// ---------------------------------------------------------------------------

private enum class OwnerStep { CREATE_INVITE, WAIT_REQUEST, WAIT_ACCEPTANCE, DONE }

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
    val establishedOwners: InitialOwnerTrustRepository = koinInject()
    val ownerPins: InitialOwnerPinRepository = koinInject()

    val families by familySpaces.observeFamilySpaces().collectAsState(initial = emptyList())
    var step by remember { mutableStateOf(OwnerStep.CREATE_INVITE) }
    var invitationText by remember { mutableStateOf("") }
    var showInviteDialog by remember { mutableStateOf(false) }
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
                            // The invitation this device just signed is the
                            // approval: a guest whose signed request verifies
                            // against it is admitted without another tap.
                            val stored = finalizationRepository.findPendingRequest(
                                result.familySpaceId,
                                result.requestId,
                            )
                            if (stored == null) {
                                status = context.getString(R.string.pairing_error_request)
                            } else {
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
                                                stored.deviceKeyId,
                                                decisionText,
                                            )
                                        ) {
                                            sent = true
                                            return@repeat
                                        }
                                        delay(ARTIFACT_SEND_RETRY_MILLIS)
                                    }
                                    if (sent) {
                                        status = null
                                        step = OwnerStep.WAIT_ACCEPTANCE
                                    } else {
                                        status =
                                            context.getString(R.string.pairing_error_generic)
                                    }
                                }
                            }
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
                        status = null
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
                                        // An install from before the pin fix holds
                                        // an established but unpinned owner — the
                                        // exact cause of the old "not allowed to
                                        // invite" error. Healing it here is
                                        // idempotent and needs no user step.
                                        val pinnedAlready = ownerPins
                                            .observeTrustedOwners()
                                            .first()
                                            .any { it.familySpaceId == family.id }
                                        if (!pinnedAlready) {
                                            val trust = establishedOwners
                                                .observeInitialOwners()
                                                .first()
                                                .firstOrNull { it.familySpaceId == family.id }
                                            if (trust != null) {
                                                runCatching {
                                                    ownerPins.pinInitialOwner(
                                                        familySpaceId = trust.familySpaceId,
                                                        ownerMemberId = trust.ownerMemberId,
                                                        ownerDeviceKeyId = trust.ownerDeviceKeyId,
                                                        ownerPublicKeyBase64 = java.util.Base64
                                                            .getEncoder()
                                                            .encodeToString(identity.publicKeyBytes),
                                                        establishedAtEpochMillis =
                                                            trust.establishedAtEpochMillis,
                                                        confirmedFingerprint =
                                                            trust.ownerDeviceKeyId,
                                                        pinnedAtEpochMillis = System
                                                            .currentTimeMillis()
                                                            .coerceAtLeast(0L),
                                                    )
                                                }
                                            }
                                        }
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
                                        // The QR shows itself: the owner's only
                                        // move is holding the code to the guest.
                                        showInviteDialog = true
                                        status = null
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
                OwnerStep.WAIT_ACCEPTANCE -> {
                    StepTitle(stringResource(R.string.pairing_owner_step_finalize))
                    StatusText(stringResource(R.string.pairing_owner_sent))
                    StatusText(status)
                }
                OwnerStep.DONE -> {
                    StepTitle(stringResource(R.string.pairing_owner_finished))
                }
            }
        }
    }
    if (showInviteDialog && invitationText.isNotBlank()) {
        QrCodeDialog(text = invitationText, onDismiss = { showInviteDialog = false })
    }
}

// ---------------------------------------------------------------------------
// Guest: scan the invite once; everything else is automatic.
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
                        status = null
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
                            val familySpaceId = accepted.invitation.familySpaceId
                            val invitationId = accepted.invitation.id
                            // A retry after a failed send finds the invitation
                            // already stored: re-scanning the same code must
                            // continue the ceremony, not refuse it.
                            val alreadyStored = receivedInvitations.findReceivedInvitation(
                                familySpaceId,
                                invitationId,
                            )
                            if (alreadyStored == null) {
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
                            }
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
            }
        }
    }
}
