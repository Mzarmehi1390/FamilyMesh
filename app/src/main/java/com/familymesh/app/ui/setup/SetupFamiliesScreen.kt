package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.content.Context
import com.familymesh.app.R
import com.familymesh.app.ui.components.SelectedText
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpace
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.storage.LocalProfileRepository
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import org.koin.compose.koinInject

/**
 * The family spaces on this installation, their initial owner, and the devices
 * finalized here.
 *
 * Everything on the screen is local: a family and an owner exist on this
 * installation only, and a device record rests on an acceptance this device
 * holds.
 */
@Composable
fun SetupFamiliesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val familySpaceRepository: FamilySpaceRepository = koinInject()
    val initialOwnerTrustRepository: InitialOwnerTrustRepository = koinInject()
    val finalizationRepository: EnrollmentFinalizationRepository = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val profileRepository: LocalProfileRepository = koinInject()

    val families by familySpaceRepository.observeFamilySpaces().collectAsState(initial = emptyList())
    val initialOwners by initialOwnerTrustRepository.observeInitialOwners().collectAsState(initial = emptyList())
    val profile by profileRepository.profile.collectAsState(initial = null)
    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var familyName by remember { mutableStateOf("") }
    var selectedFamilySpaceId by remember { mutableStateOf("") }
    var bootstrapFamilySpaceId by remember { mutableStateOf<String?>(null) }
    var isEstablishingOwner by remember { mutableStateOf(false) }
    var renamingFamilyId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val authenticatedDevices by finalizationRepository
        .observeAuthenticatedDevices(selectedFamilySpaceId)
        .collectAsState(initial = emptyList())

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

    val displayName = profile?.displayName.orEmpty()

    SetupScreen(
        title = stringResource(R.string.setup_row_families),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_families_section)) {
                SetupRowContent {
                    Text(
                        text = if (families.isEmpty()) {
                            stringResource(R.string.setup_no_families)
                        } else {
                            stringResource(R.string.setup_family_count, families.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                families.forEach { space ->
                    FamilyRow(
                        space = space,
                        ownerKeyId = initialOwners.firstOrNull { it.familySpaceId == space.id }
                            ?.ownerDeviceKeyId,
                        selected = space.id == selectedFamilySpaceId,
                        canEstablishOwner = deviceIdentity != null &&
                            !isEstablishingOwner &&
                            displayName.isNotBlank(),
                        onSelect = { selectedFamilySpaceId = space.id },
                        onEstablishOwner = { bootstrapFamilySpaceId = space.id },
                        onRename = {
                            renamingFamilyId = space.id
                            renameDraft = space.name
                        },
                    )
                }
            }

            SetupSection(stringResource(R.string.setup_create_family_title)) {
                SetupRowContent {
                    OutlinedTextField(
                        value = familyName,
                        onValueChange = { familyName = it.take(FamilySpace.MAX_NAME_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_family_name_label)) },
                        supportingText = { Text(stringResource(R.string.setup_family_name_supporting)) },
                        singleLine = true,
                    )
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                runCatching {
                                    familySpaceRepository.createFamilySpace(
                                        name = familyName,
                                        createdAtEpochMillis = System.currentTimeMillis(),
                                    )
                                }.onSuccess {
                                    familyName = ""
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.setup_family_created)
                                    )
                                }.onFailure {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.setup_family_create_failed)
                                    )
                                }
                            }
                        },
                        enabled = profile != null && familyName.trim().isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_create_family_title)) }
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.setup_join_unavailable)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_join_with_invitation)) }
                }
            }

            SetupSection(stringResource(R.string.chat_devices)) {
                SetupRowContent {
                    val selectedSpace = families.firstOrNull { it.id == selectedFamilySpaceId }
                    Text(
                        text = if (selectedSpace == null) {
                            stringResource(R.string.setup_devices_choose_family)
                        } else {
                            stringResource(R.string.setup_devices_for_family, selectedSpace.name)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (families.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            families.forEach { space ->
                                OutlinedButton(onClick = { selectedFamilySpaceId = space.id }) {
                                    SelectedText(space.name, space.id == selectedFamilySpaceId)
                                }
                            }
                        }
                    }
                    if (selectedSpace != null && authenticatedDevices.isEmpty()) {
                        Text(stringResource(R.string.setup_no_devices))
                    }
                    authenticatedDevices.forEach { member ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                roleLabel(context, member.role),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                stringResource(R.string.setup_device_key_row, member.deviceKeyId),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                stringResource(
                                    R.string.setup_joined_row,
                                    java.text.DateFormat.getDateTimeInstance()
                                        .format(java.util.Date(member.joinedAtEpochMillis)),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.setup_devices_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    renamingFamilyId?.let { familyId ->
        val targetSpace = families.firstOrNull { it.id == familyId }
        AlertDialog(
            onDismissRequest = { renamingFamilyId = null },
            title = { Text(stringResource(R.string.family_rename_row)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(FamilySpace.MAX_NAME_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.setup_family_name_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                NeuButton(
                    enabled = renameDraft.isNotBlank(),
                    onClick = {
                        coroutineScope.launch {
                            val saved = runCatching {
                                familySpaceRepository.renameFamilySpace(
                                    familySpaceId = familyId,
                                    name = renameDraft,
                                )
                            }.getOrDefault(false)
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    if (saved) R.string.family_rename_saved
                                    else R.string.setup_family_create_failed,
                                )
                            )
                            renamingFamilyId = null
                        }
                    },
                ) { Text(stringResource(R.string.family_rename_confirm)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { renamingFamilyId = null }) {
                    Text(stringResource(R.string.setup_cancel))
                }
            },
        )
    }
    bootstrapFamilySpaceId?.let { familyId ->
        val targetSpace = families.firstOrNull { it.id == familyId }
        AlertDialog(
            onDismissRequest = { if (!isEstablishingOwner) bootstrapFamilySpaceId = null },
            title = { Text(stringResource(R.string.setup_owner_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.setup_owner_dialog_text,
                        targetSpace?.name ?: stringResource(R.string.setup_this_family),
                    )
                )
            },
            confirmButton = {
                NeuButton(
                    enabled = !isEstablishingOwner && deviceIdentity != null && displayName.isNotBlank(),
                    onClick = {
                        val identity = deviceIdentity ?: return@NeuButton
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
                    },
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
                    onClick = { bootstrapFamilySpaceId = null },
                ) { Text(stringResource(R.string.setup_cancel)) }
            },
        )
    }
}

@Composable
private fun FamilyRow(
    space: FamilySpace,
    ownerKeyId: String?,
    selected: Boolean,
    canEstablishOwner: Boolean,
    onSelect: () -> Unit,
    onEstablishOwner: () -> Unit,
    onRename: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SelectedText(
            text = space.name,
            selected = selected,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.setup_local_id_row, space.id.take(8)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onRename, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.family_rename_row))
        }
        if (ownerKeyId == null) {
            OutlinedButton(
                onClick = onEstablishOwner,
                enabled = canEstablishOwner,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.setup_make_initial_owner)) }
            if (!canEstablishOwner) {
                Text(
                    stringResource(R.string.setup_make_owner_needs_identity),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            Text(
                stringResource(R.string.setup_owner_established_row, ownerKeyId.take(16)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!selected) {
            OutlinedButton(onClick = onSelect, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_select_family))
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
