package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.familymesh.app.R
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.InitialOwnerPinResult
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.identity.DeviceEnrollmentProofAcceptanceService
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentDecisionAcceptanceResult
import com.familymesh.core.identity.EnrollmentDecisionAcceptanceService
import com.familymesh.core.identity.EnrollmentDecisionOutcome
import com.familymesh.core.identity.EnrollmentDecisionTextCodec
import com.familymesh.core.identity.InitialOwnerTrustBundle
import com.familymesh.core.identity.InitialOwnerTrustBundleCodec
import com.familymesh.core.identity.OwnerDecisionIssuanceResult
import com.familymesh.core.identity.OwnerDecisionIssuanceService
import com.familymesh.core.identity.OwnerInboxEntry
import com.familymesh.core.identity.OwnerInboxResult
import com.familymesh.core.identity.OwnerInboxService
import com.familymesh.core.identity.OwnerInboxState
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.app.ui.qr.QrCodeDialog
import com.familymesh.app.ui.qr.QrScannerScreen
import org.koin.compose.koinInject

/**
 * The owner's side of an enrollment: a signed decision for a request, and the
 * pin that makes a family's owner trusted on this installation.
 *
 * Only the device recorded as this installation's initial owner can sign a
 * decision, an approval adds no member, and a pin proves nothing until the
 * fingerprint has been compared out of band.
 */
@Composable
fun SetupOwnerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val proofAcceptanceService: DeviceEnrollmentProofAcceptanceService = koinInject()
    val initialOwnerTrustRepository: InitialOwnerTrustRepository = koinInject()
    val initialOwnerPinRepository: InitialOwnerPinRepository = koinInject()
    val decisionAcceptanceService: EnrollmentDecisionAcceptanceService = koinInject()
    val ownerDecisionIssuanceService: OwnerDecisionIssuanceService = koinInject()
    val ownerInboxService: OwnerInboxService = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    val pendingRequests by proofAcceptanceService.observePendingRequests()
        .collectAsState(initial = emptyList())
    val initialOwners by initialOwnerTrustRepository.observeInitialOwners()
        .collectAsState(initial = emptyList())
    val trustedOwners by initialOwnerPinRepository.observeTrustedOwners()
        .collectAsState(initial = emptyList())
    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var inboxEntries by remember { mutableStateOf<Map<String, OwnerInboxEntry>>(emptyMap()) }
    var inboxRevision by remember { mutableStateOf(0) }
    var generatedDecisionText by remember { mutableStateOf("") }
    var importedDecisionText by remember { mutableStateOf("") }
    var decisionStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingDecision by remember { mutableStateOf(false) }
    var importedOwnerBundleText by remember { mutableStateOf("") }
    var ownerFingerprintConfirmation by remember { mutableStateOf("") }
    var ownerBundlePreview by remember { mutableStateOf<InitialOwnerTrustBundle?>(null) }
    var ownerBundleStatus by remember { mutableStateOf<String?>(null) }
    var isPinningOwner by remember { mutableStateOf(false) }

    LaunchedEffect(deviceKeyManager) {
        deviceIdentity = runCatching { deviceKeyManager.getPublicIdentity() }.getOrNull()
    }
    LaunchedEffect(pendingRequests, inboxRevision) {
        inboxEntries = when (val result = ownerInboxService.entries(pendingRequests)) {
            is OwnerInboxResult.Available -> result.entries.associateBy { it.request.requestId }
            OwnerInboxResult.Unavailable -> emptyMap()
        }
    }
    var qrDialogText by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    if (scanning) {
        // The scan fills only the field; the acceptance button still runs the
        // signature and trust checks, so nothing is recorded on a scan alone.
        QrScannerScreen(
            onResult = { text ->
                importedDecisionText = text.take(4000)
                scanning = false
            },
            onClose = { scanning = false },
        )
        return
    }

    SetupScreen(
        title = stringResource(R.string.setup_row_owner),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_owner_decisions)) {
                SetupRowContent {
                    Text(
                        stringResource(R.string.setup_owner_decisions_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (pendingRequests.isEmpty()) {
                        Text(
                            stringResource(R.string.setup_decision_no_pending_request),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                pendingRequests.forEach { request ->
                    val ownerAnchor = initialOwners
                        .firstOrNull { it.familySpaceId == request.familySpaceId }
                    val inboxEntry = inboxEntries[request.requestId]
                    val canDecide = deviceIdentity?.keyId != null &&
                        deviceIdentity?.keyId == ownerAnchor?.ownerDeviceKeyId &&
                        System.currentTimeMillis() < request.expiresAtEpochMillis &&
                        inboxEntry?.isTerminal != true
                    SetupRowContent {
                        if (request.displayName.isNotBlank()) {
                            Text(
                                request.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            stringResource(
                                R.string.setup_owner_request_row,
                                request.requestId.take(12),
                                request.deviceKeyId.take(16),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            stringResource(
                                R.string.inspected_family,
                                families.firstOrNull { it.id == request.familySpaceId }?.name
                                    ?: request.familySpaceId.take(12),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (request.invitationId.isNotBlank()) {
                            Text(
                                stringResource(
                                    R.string.setup_owner_invitation_row,
                                    request.invitationId.take(12),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            stringResource(
                                R.string.setup_owner_state_row,
                                inboxStateLabel(inboxEntry?.state),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeuButton(
                                enabled = canDecide && !isProcessingDecision,
                                onClick = {
                                    isProcessingDecision = true
                                    coroutineScope.launch {
                                        try {
                                            decisionStatus = when (
                                                val result = ownerDecisionIssuanceService.issue(
                                                    request = request,
                                                    outcome = EnrollmentDecisionOutcome.APPROVED,
                                                    decidedAtEpochMillis = System
                                                        .currentTimeMillis().coerceAtLeast(0L),
                                                )
                                            ) {
                                                is OwnerDecisionIssuanceResult.Issued -> {
                                                    generatedDecisionText = result.decisionText
                                                    inboxRevision += 1
                                                    context.getString(
                                                        R.string.setup_decision_approved_issued
                                                    )
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    context.getString(
                                                        if (result.approved) {
                                                            R.string.setup_decision_already_approved
                                                        } else {
                                                            R.string.setup_decision_already_rejected
                                                        }
                                                    )
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    context.getString(
                                                        R.string.setup_decision_not_decidable
                                                    )
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    context.getString(R.string.setup_decision_no_owner)
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    context.getString(
                                                        R.string.setup_decision_invalid_time
                                                    )
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    context.getString(
                                                        R.string.setup_decision_unavailable
                                                    )
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = context.getString(
                                                R.string.setup_decision_failed
                                            )
                                        } finally {
                                            isProcessingDecision = false
                                        }
                                    }
                                },
                            ) { Text(stringResource(R.string.setup_approve)) }
                            OutlinedButton(
                                enabled = canDecide && !isProcessingDecision,
                                onClick = {
                                    isProcessingDecision = true
                                    coroutineScope.launch {
                                        try {
                                            decisionStatus = when (
                                                val result = ownerDecisionIssuanceService.issue(
                                                    request = request,
                                                    outcome = EnrollmentDecisionOutcome.REJECTED,
                                                    decidedAtEpochMillis = System
                                                        .currentTimeMillis().coerceAtLeast(0L),
                                                )
                                            ) {
                                                is OwnerDecisionIssuanceResult.Issued -> {
                                                    generatedDecisionText = result.decisionText
                                                    inboxRevision += 1
                                                    context.getString(
                                                        R.string.setup_decision_rejected_issued
                                                    )
                                                }
                                                is OwnerDecisionIssuanceResult.AlreadyIssued -> {
                                                    generatedDecisionText = result.decisionText
                                                    context.getString(
                                                        if (result.approved) {
                                                            R.string.setup_decision_already_approved
                                                        } else {
                                                            R.string.setup_decision_already_rejected
                                                        }
                                                    )
                                                }
                                                OwnerDecisionIssuanceResult.RequestNotDecidable ->
                                                    context.getString(
                                                        R.string.setup_decision_not_decidable
                                                    )
                                                OwnerDecisionIssuanceResult.NoLocalOwner ->
                                                    context.getString(R.string.setup_decision_no_owner)
                                                OwnerDecisionIssuanceResult.InvalidRequest ->
                                                    context.getString(
                                                        R.string.setup_decision_invalid_time
                                                    )
                                                OwnerDecisionIssuanceResult.Unavailable ->
                                                    context.getString(
                                                        R.string.setup_decision_unavailable
                                                    )
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            decisionStatus = context.getString(
                                                R.string.setup_decision_failed
                                            )
                                        } finally {
                                            isProcessingDecision = false
                                        }
                                    }
                                },
                            ) { Text(stringResource(R.string.setup_reject)) }
                        }
                        if (!canDecide) {
                            Text(
                                stringResource(R.string.setup_decision_owner_only_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (generatedDecisionText.isNotBlank()) {
                    SetupRowContent {
                        OutlinedTextField(
                            value = generatedDecisionText,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.setup_decision_code_label)) },
                            minLines = 3,
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedDecisionText))
                                decisionStatus = context.getString(R.string.setup_decision_copied)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.setup_copy_decision)) }
                        OutlinedButton(
                            onClick = { qrDialogText = generatedDecisionText },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.qr_show)) }
                    }
                }
                SetupRowContent {
                    Text(
                        stringResource(R.string.setup_receive_decision),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = importedDecisionText,
                        onValueChange = {
                            importedDecisionText = it.take(4000)
                            decisionStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_decision_paste_label)) },
                        minLines = 3,
                        enabled = !isProcessingDecision,
                    )
                    OutlinedButton(
                        enabled = !isProcessingDecision,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { scanning = true },
                    ) { Text(stringResource(R.string.qr_scan)) }
                    OutlinedButton(
                        enabled = importedDecisionText.isNotBlank() && !isProcessingDecision,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            isProcessingDecision = true
                            coroutineScope.launch {
                                try {
                                    val decoded = EnrollmentDecisionTextCodec
                                        .decode(importedDecisionText.trim())
                                    decisionStatus = when (
                                        decisionAcceptanceService.accept(
                                            decoded,
                                            System.currentTimeMillis().coerceAtLeast(0L),
                                        )
                                    ) {
                                        EnrollmentDecisionAcceptanceResult.RECORDED ->
                                            context.getString(
                                                if (decoded.outcome ==
                                                    EnrollmentDecisionOutcome.APPROVED
                                                ) {
                                                    R.string.setup_decision_recorded_approved
                                                } else {
                                                    R.string.setup_decision_recorded_rejected
                                                }
                                            )
                                        EnrollmentDecisionAcceptanceResult.ALREADY_RECORDED ->
                                            context.getString(
                                                R.string.setup_decision_already_recorded
                                            )
                                        EnrollmentDecisionAcceptanceResult.INVALID_OR_UNTRUSTED ->
                                            context.getString(
                                                R.string.setup_decision_invalid_or_untrusted
                                            )
                                        EnrollmentDecisionAcceptanceResult.REQUEST_NOT_PENDING ->
                                            context.getString(
                                                R.string.setup_decision_no_pending_request
                                            )
                                        EnrollmentDecisionAcceptanceResult.CONFLICT ->
                                            context.getString(R.string.setup_decision_conflict)
                                        EnrollmentDecisionAcceptanceResult.STORAGE_UNAVAILABLE ->
                                            context.getString(
                                                R.string.setup_decision_storage_unavailable
                                            )
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    decisionStatus = context.getString(
                                        R.string.setup_decision_malformed
                                    )
                                } finally {
                                    isProcessingDecision = false
                                }
                            }
                        },
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingDecision) R.string.setup_checking
                                else R.string.setup_check_and_store_decision
                            )
                        )
                    }
                    decisionStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SetupSection(stringResource(R.string.setup_trust_section)) {
                SetupRowContent {
                    Text(
                        stringResource(R.string.setup_trust_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importedOwnerBundleText,
                        onValueChange = {
                            importedOwnerBundleText = it.take(4000)
                            ownerBundlePreview = null
                            ownerBundleStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_owner_bundle_label)) },
                        minLines = 3,
                        enabled = !isPinningOwner,
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                val decoded = InitialOwnerTrustBundleCodec
                                    .decode(importedOwnerBundleText.trim())
                                if (families.none { it.id == decoded.familySpaceId }) {
                                    ownerBundlePreview = null
                                    ownerBundleStatus = context.getString(
                                        R.string.setup_family_not_stored
                                    )
                                } else {
                                    ownerBundlePreview = decoded
                                    ownerFingerprintConfirmation = ""
                                    ownerBundleStatus = context.getString(
                                        R.string.setup_bundle_signature_valid
                                    )
                                }
                            } catch (_: Exception) {
                                ownerBundlePreview = null
                                ownerBundleStatus = context.getString(
                                    R.string.setup_bundle_invalid
                                )
                            }
                        },
                        enabled = importedOwnerBundleText.isNotBlank() && !isPinningOwner,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_check_owner_bundle)) }
                    ownerBundlePreview?.let { bundle ->
                        Text(
                            stringResource(R.string.setup_family_id_row, bundle.familySpaceId),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            stringResource(R.string.setup_owner_fingerprint_compare),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            bundle.ownerDeviceKeyId,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedTextField(
                            value = ownerFingerprintConfirmation,
                            onValueChange = { ownerFingerprintConfirmation = it.take(128) },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(stringResource(R.string.setup_confirmed_fingerprint_label))
                            },
                            singleLine = true,
                            enabled = !isPinningOwner,
                        )
                        NeuButton(
                            onClick = {
                                isPinningOwner = true
                                coroutineScope.launch {
                                    try {
                                        val result = initialOwnerPinRepository
                                            .pinInitialOwner(
                                                familySpaceId = bundle.familySpaceId,
                                                ownerMemberId = bundle.ownerMemberId,
                                                ownerDeviceKeyId = bundle.ownerDeviceKeyId,
                                                ownerPublicKeyBase64 = Base64.getEncoder()
                                                    .encodeToString(bundle.publicKeyBytes),
                                                establishedAtEpochMillis =
                                                    bundle.establishedAtEpochMillis,
                                                confirmedFingerprint =
                                                    ownerFingerprintConfirmation,
                                                pinnedAtEpochMillis = System
                                                    .currentTimeMillis()
                                                    .coerceAtLeast(
                                                        bundle.establishedAtEpochMillis
                                                    ),
                                            )
                                        ownerBundleStatus = when (result) {
                                            InitialOwnerPinResult.PINNED ->
                                                context.getString(R.string.setup_owner_pinned)
                                            InitialOwnerPinResult.ALREADY_PINNED ->
                                                context.getString(
                                                    R.string.setup_owner_already_pinned
                                                )
                                            InitialOwnerPinResult.CONFLICT ->
                                                context.getString(
                                                    R.string.setup_owner_pin_conflict
                                                )
                                        }
                                    } catch (_: Exception) {
                                        ownerBundleStatus = context.getString(
                                            R.string.setup_owner_pin_failed
                                        )
                                    } finally {
                                        isPinningOwner = false
                                    }
                                }
                            },
                            enabled = !isPinningOwner &&
                                ownerFingerprintConfirmation.trim()
                                    .equals(bundle.ownerDeviceKeyId, ignoreCase = true),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    if (isPinningOwner) R.string.setup_saving
                                    else R.string.setup_confirm_and_pin_owner
                                )
                            )
                        }
                    }
                    ownerBundleStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                trustedOwners.forEach { owner ->
                    SetupRowContent {
                        Text(
                            stringResource(
                                R.string.setup_pinned_owner_row,
                                owner.familySpaceId.take(12),
                                owner.ownerDeviceKeyId.take(16),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    qrDialogText?.let { text ->
        QrCodeDialog(text = text, onDismiss = { qrDialogText = null })
    }
}


/** The inbox state as a sentence, so the row never prints an enum name. */
@Composable
private fun inboxStateLabel(state: OwnerInboxState?): String = stringResource(
    when (state) {
        OwnerInboxState.PENDING_REVIEW -> R.string.setup_owner_state_pending_review
        OwnerInboxState.APPROVED_WAITING_ACCEPTANCE -> R.string.setup_owner_state_approved_waiting
        OwnerInboxState.REJECTED -> R.string.setup_owner_state_rejected
        null -> R.string.setup_owner_state_unavailable
    }
)
