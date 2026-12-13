package com.familymesh.app.ui.setup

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
import com.familymesh.app.R
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentAcceptanceSigner
import com.familymesh.core.identity.EnrollmentAcceptanceTextCodec
import com.familymesh.core.identity.EnrollmentDecisionOutcome
import com.familymesh.core.identity.EnrollmentDecisionTextCodec
import com.familymesh.core.identity.EnrollmentFinalizationOutcome
import com.familymesh.core.identity.EnrollmentFinalizationService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.app.ui.qr.QrCodeDialog
import com.familymesh.app.ui.qr.QrScannerScreen
import org.koin.compose.koinInject

/**
 * The last two moves of an enrollment: the applicant signs an acceptance for
 * the owner's approved decision, and the owner's device finalizes it.
 *
 * Finalizing writes the membership record on that device only, so the record is
 * local and the other installations are not told.
 */
@Composable
fun SetupFinalizeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val messageSigner: DeviceMessageSigner = koinInject()
    val enrollmentFinalizationService: EnrollmentFinalizationService = koinInject()

    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var importedApprovalForAcceptance by remember { mutableStateOf("") }
    var generatedAcceptanceText by remember { mutableStateOf("") }
    var importedAcceptanceText by remember { mutableStateOf("") }
    var acceptanceStatus by remember { mutableStateOf<String?>(null) }
    var isProcessingAcceptance by remember { mutableStateOf(false) }

    LaunchedEffect(deviceKeyManager) {
        deviceIdentity = runCatching { deviceKeyManager.getPublicIdentity() }.getOrNull()
    }
    var qrDialogText by remember { mutableStateOf<String?>(null) }
    var scanTarget by remember { mutableStateOf<FinalizeScanTarget?>(null) }
    if (scanTarget != null) {
        // The scan fills only the field; the sign and finalize buttons still
        // run the signature and trust checks, so nothing is recorded on a scan
        // alone.
        scanTarget?.let { target ->
            QrScannerScreen(
                onResult = { text ->
                    when (target) {
                        FinalizeScanTarget.DECISION ->
                            importedApprovalForAcceptance = text.take(4000)
                        FinalizeScanTarget.ACCEPTANCE ->
                            importedAcceptanceText = text.take(7000)
                    }
                    scanTarget = null
                },
                onClose = { scanTarget = null },
            )
        }
        return
    }

    SetupScreen(
        title = stringResource(R.string.setup_row_finalize),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_finalization_section)) {
                SetupRowContent {
                    Text(
                        stringResource(R.string.setup_finalization_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = importedApprovalForAcceptance,
                        onValueChange = {
                            importedApprovalForAcceptance = it.take(4000)
                            generatedAcceptanceText = ""
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(stringResource(R.string.setup_approval_for_acceptance_label))
                        },
                        minLines = 3,
                        enabled = !isProcessingAcceptance,
                    )
                    OutlinedButton(
                        enabled = !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { scanTarget = FinalizeScanTarget.DECISION },
                    ) { Text(stringResource(R.string.qr_scan)) }
                    NeuButton(
                        onClick = {
                            isProcessingAcceptance = true
                            coroutineScope.launch {
                                try {
                                    val decision = EnrollmentDecisionTextCodec
                                        .decode(importedApprovalForAcceptance.trim())
                                    val identity = deviceKeyManager.getPublicIdentity()
                                        ?: throw IllegalStateException(
                                            context.getString(R.string.setup_identity_unavailable)
                                        )
                                    val signed = EnrollmentAcceptanceSigner(messageSigner).sign(
                                        decision = decision,
                                        applicantIdentity = identity,
                                        acceptedAtEpochMillis = System
                                            .currentTimeMillis().coerceAtLeast(0L),
                                    )
                                    generatedAcceptanceText = EnrollmentAcceptanceTextCodec
                                        .encode(signed)
                                    acceptanceStatus = context.getString(
                                        R.string.setup_acceptance_signed
                                    )
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = context.getString(
                                        R.string.setup_acceptance_failed
                                    )
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedApprovalForAcceptance.isNotBlank() &&
                            deviceIdentity != null &&
                            !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth(),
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
                            label = {
                                Text(stringResource(R.string.setup_acceptance_code_label))
                            },
                            minLines = 3,
                        )
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(
                                    AnnotatedString(generatedAcceptanceText)
                                )
                                acceptanceStatus = context.getString(
                                    R.string.setup_acceptance_copied
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.setup_copy_acceptance)) }
                        OutlinedButton(
                            onClick = { qrDialogText = generatedAcceptanceText },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.qr_show)) }
                    }
                }
            }

            SetupSection(stringResource(R.string.setup_finalization_owner_section)) {
                SetupRowContent {
                    OutlinedTextField(
                        value = importedAcceptanceText,
                        onValueChange = {
                            importedAcceptanceText = it.take(7000)
                            acceptanceStatus = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(stringResource(R.string.setup_acceptance_paste_label))
                        },
                        minLines = 3,
                        enabled = !isProcessingAcceptance,
                    )
                    OutlinedButton(
                        enabled = !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { scanTarget = FinalizeScanTarget.ACCEPTANCE },
                    ) { Text(stringResource(R.string.qr_scan)) }
                    OutlinedButton(
                        onClick = {
                            isProcessingAcceptance = true
                            coroutineScope.launch {
                                try {
                                    val acceptance = EnrollmentAcceptanceTextCodec
                                        .decode(importedAcceptanceText.trim())
                                    acceptanceStatus = when (
                                        enrollmentFinalizationService.finalize(
                                            acceptance = acceptance,
                                            nowEpochMillis = System
                                                .currentTimeMillis().coerceAtLeast(0L),
                                        )
                                    ) {
                                        EnrollmentFinalizationOutcome.Finalized ->
                                            context.getString(R.string.setup_finalized)
                                        EnrollmentFinalizationOutcome.AlreadyFinalized ->
                                            context.getString(R.string.setup_already_finalized)
                                        EnrollmentFinalizationOutcome.InvalidOrUntrusted ->
                                            context.getString(
                                                R.string.setup_finalize_invalid_or_untrusted
                                            )
                                        EnrollmentFinalizationOutcome.RequestNotPending ->
                                            context.getString(
                                                R.string.setup_finalize_no_pending_request
                                            )
                                        EnrollmentFinalizationOutcome.Conflict ->
                                            context.getString(R.string.setup_finalize_conflict)
                                        EnrollmentFinalizationOutcome.StorageUnavailable ->
                                            context.getString(
                                                R.string.setup_finalize_storage_unavailable
                                            )
                                        EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded ->
                                            context.getString(
                                                R.string.setup_owner_decision_not_recorded
                                            )
                                        EnrollmentFinalizationOutcome.OwnerDecisionMismatch ->
                                            context.getString(
                                                R.string.setup_owner_decision_mismatch
                                            )
                                        EnrollmentFinalizationOutcome.InvitationBindingMismatch ->
                                            context.getString(
                                                R.string.setup_invitation_binding_mismatch
                                            )
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    acceptanceStatus = context.getString(
                                        R.string.setup_acceptance_malformed
                                    )
                                } finally {
                                    isProcessingAcceptance = false
                                }
                            }
                        },
                        enabled = importedAcceptanceText.isNotBlank() &&
                            !isProcessingAcceptance,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (isProcessingAcceptance) R.string.setup_finalizing
                                else R.string.setup_check_and_finalize
                            )
                        )
                    }
                    acceptanceStatus?.let {
                        Text(
                            it,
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

/** Which field a scanned pairing code fills on this screen. */
private enum class FinalizeScanTarget {
    DECISION,
    ACCEPTANCE,
}
