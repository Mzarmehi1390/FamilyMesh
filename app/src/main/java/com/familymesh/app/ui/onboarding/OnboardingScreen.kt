package com.familymesh.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.invitation.InvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.NeuSurface
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.storage.LocalProfileRepository
import com.familymesh.app.ui.components.ensurePublicIdentity
import com.familymesh.app.ui.components.createSignedInvitationText
import com.familymesh.app.ui.qr.QrCodeDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The guided first run: your name, your family, the owner decision, the first
 * invitation — one screen at a time, in everyday words, with the help screen
 * reachable from the footer and never in the way. The technical screens keep
 * existing for everything this flow does; this is only the path through them.
 */
@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenInvitations: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val profileRepository: LocalProfileRepository = koinInject()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val initialOwnerTrustRepository: InitialOwnerTrustRepository = koinInject()
    val initialOwnerPinRepository: com.familymesh.core.common.domain.InitialOwnerPinRepository =
        koinInject()
    val invitationRepository: InvitationRepository = koinInject()
    val invitationSigner: FamilyInvitationSigner = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()

    var step by remember { mutableStateOf(1) }
    val profile by profileRepository.profile.collectAsState(initial = null)
    var displayName by remember { mutableStateOf("") }
    var familyName by remember { mutableStateOf("") }
    var createdFamilyId by remember { mutableStateOf<String?>(null) }
    var createdFamilyName by remember { mutableStateOf("") }
    var inviteText by remember { mutableStateOf("") }
    var showQr by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        val saved = profile?.displayName.orEmpty()
        if (displayName.isBlank() && saved.isNotBlank()) displayName = saved
        // A name this device already holds was asked for once; the guide
        // resumes at the family step instead of asking for it again.
        if (saved.isNotBlank() && step == 1) step = 2
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "FamilyMesh",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(24.dp))
            when (step) {
                1 -> {
                    Text(
                        text = stringResource(R.string.onboarding_name_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_name_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_display_name_label)) },
                        singleLine = true,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                busy = true
                                try {
                                    profileRepository.updateDisplayName(displayName.trim())
                                    step = 2
                                } catch (_: Exception) {
                                    status = context.getString(R.string.onboarding_name_failed)
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy && profile != null && displayName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.welcome_start)) }
                }
                2 -> {
                    Text(
                        text = stringResource(R.string.onboarding_family_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_family_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedTextField(
                        value = familyName,
                        onValueChange = { familyName = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_family_name_label)) },
                        singleLine = true,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                busy = true
                                try {
                                    val space = familySpaceRepository.createFamilySpace(
                                        name = familyName.trim(),
                                        createdAtEpochMillis = System.currentTimeMillis(),
                                    )
                                    createdFamilyId = space.id
                                    createdFamilyName = space.name
                                    step = 3
                                } catch (_: Exception) {
                                    status = context.getString(R.string.setup_family_create_failed)
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        enabled = !busy && familyName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_create_family_title)) }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onOpenInvitations, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.onboarding_join_with_invitation))
                    }
                }
                3 -> {
                    Text(
                        text = stringResource(R.string.onboarding_owner_title, createdFamilyName),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.setup_owner_dialog_text,
                            createdFamilyName,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    NeuButton(
                        onClick = {
                            val familyId = createdFamilyId
                            if (familyId == null) {
                                status = context.getString(R.string.no_device_identity)
                            } else {
                                coroutineScope.launch {
                                    busy = true
                                    try {
                                        // On a fresh install there is no signing key yet. Create one
                                        // here instead of dead-ending: a new key is only created when
                                        // none exists, and an existing key is never replaced.
                                        val ensured = deviceKeyManager.ensurePublicIdentity()
                                        val keyId = ensured?.keyId
                                        if (keyId == null) {
                                            status = context.getString(R.string.no_device_identity)
                                        } else {
                                            val established = initialOwnerTrustRepository
                                                .establishInitialOwner(
                                                    familySpaceId = familyId,
                                                    ownerDeviceKeyId = keyId,
                                                    displayName = displayName.trim(),
                                                    establishedAtEpochMillis = System
                                                        .currentTimeMillis()
                                                        .coerceAtLeast(0L),
                                            )
                                            // The pin is what the membership resolver
                                            // reads: without it this device's own
                                            // invitations are refused with "not
                                            // authorized", so the owner pins itself
                                            // right here, the moment it established.
                                            val trust = initialOwnerTrustRepository
                                                .observeInitialOwners()
                                                .first()
                                                .firstOrNull { it.familySpaceId == familyId }
                                            val pinned = if (trust != null && ensured != null) {
                                                try {
                                                    initialOwnerPinRepository.pinInitialOwner(
                                                        familySpaceId = trust.familySpaceId,
                                                        ownerMemberId = trust.ownerMemberId,
                                                        ownerDeviceKeyId = trust.ownerDeviceKeyId,
                                                        ownerPublicKeyBase64 = java.util.Base64
                                                            .getEncoder()
                                                            .encodeToString(ensured.publicKeyBytes),
                                                        establishedAtEpochMillis =
                                                            trust.establishedAtEpochMillis,
                                                        confirmedFingerprint =
                                                            trust.ownerDeviceKeyId,
                                                        pinnedAtEpochMillis = System
                                                            .currentTimeMillis()
                                                            .coerceAtLeast(0L),
                                                    )
                                                    true
                                                } catch (_: Exception) {
                                                    false
                                                }
                                            } else {
                                                false
                                            }
                                            status = context.getString(
                                                if (established) {
                                                    R.string.setup_owner_established
                                                } else {
                                                    R.string.setup_owner_already_established
                                                },
                                            )
                                            step = 4
                                        }
                                    } catch (_: Exception) {
                                        status = context.getString(R.string.setup_owner_failed)
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                        enabled = !busy && createdFamilyId != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_confirm_owner)) }
                }
                else -> {
                    Text(
                        text = stringResource(R.string.onboarding_invite_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_invite_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    if (inviteText.isNotBlank()) {
                        NeuSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = inviteText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 4,
                                )
                            }
                        }
                    }
                    NeuButton(
                        onClick = {
                            val familyId = createdFamilyId
                            if (familyId == null) {
                                status = context.getString(R.string.no_device_identity)
                            } else {
                                coroutineScope.launch {
                                    busy = true
                                    try {
                                        val device = deviceKeyManager.ensurePublicIdentity()
                                        if (device == null) {
                                            status =
                                                context.getString(R.string.no_device_identity)
                                        } else {
                                            val artifact = createSignedInvitationText(
                                                repository = invitationRepository,
                                                signer = invitationSigner,
                                                identity = device,
                                                familySpaceId = familyId,
                                                role = FamilyRole.MEMBER,
                                                lifetimeMillis = 24L * 60L * 60L * 1000L,
                                                nowEpochMillis = System.currentTimeMillis(),
                                            )
                                            inviteText = artifact.text
                                            status = context.getString(
                                                R.string.invitation_created,
                                                artifact.invitation
                                                    .inviterKeyFingerprint()
                                                    .take(16),
                                            )
                                        }
                                    } catch (_: Exception) {
                                        status = context.getString(
                                            R.string.invitation_create_failed,
                                        )
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                        enabled = !busy && inviteText.isBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.create_invitation)) }
                    if (inviteText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        NeuButton(
                            onClick = { showQr = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.qr_show)) }
                        Spacer(modifier = Modifier.height(8.dp))
                        NeuButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.onboarding_done))
                        }
                    }
                }
            }
            status?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            TextButton(
                onClick = onOpenHelp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_more),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
    if (showQr && inviteText.isNotBlank()) {
        QrCodeDialog(text = inviteText, onDismiss = { showQr = false })
    }
}
