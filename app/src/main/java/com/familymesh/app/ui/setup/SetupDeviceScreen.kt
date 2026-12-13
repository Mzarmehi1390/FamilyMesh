package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import com.familymesh.app.R
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceKeyManagerException
import com.familymesh.core.identity.DeviceKeySecurityInfoProvider
import com.familymesh.core.identity.DeviceKeySecurityLevel
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.storage.LocalProfileRepository
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import org.koin.compose.koinInject

/**
 * This installation's own profile and signing identity.
 *
 * The screen states what the key proves: control of one device key, not
 * membership in a family.
 */
@Composable
fun SetupDeviceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val profileRepository: LocalProfileRepository = koinInject()
    val deviceKeyManager: DeviceKeyManager = koinInject()
    val keySecurityInfoProvider: DeviceKeySecurityInfoProvider = koinInject()

    val profile by profileRepository.profile.collectAsState(initial = null)
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var deviceIdentity by remember { mutableStateOf<DevicePublicIdentity?>(null) }
    var identityError by remember { mutableStateOf<String?>(null) }
    var keySecurityLevel by remember { mutableStateOf<DeviceKeySecurityLevel?>(null) }
    var isCreatingIdentity by remember { mutableStateOf(false) }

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
                is DeviceKeyManagerException.CorruptKeyMaterial ->
                    context.getString(R.string.setup_identity_needs_recovery)
                else -> context.getString(R.string.setup_identity_storage_unavailable)
            }
        } catch (_: Exception) {
            identityError = context.getString(R.string.setup_identity_unreadable)
        }
    }

    SetupScreen(
        title = stringResource(R.string.setup_row_device),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_profile_section)) {
                SetupRowContent {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.setup_display_name_label)) },
                        singleLine = true,
                        supportingText = { Text(stringResource(R.string.setup_display_name_supporting)) },
                    )
                    NeuButton(
                        onClick = {
                            coroutineScope.launch {
                                runCatching { profileRepository.updateDisplayName(displayName) }
                                    .onSuccess {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.setup_display_name_saved)
                                        )
                                    }
                                    .onFailure {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.setup_display_name_required)
                                        )
                                    }
                            }
                        },
                        enabled = profile != null &&
                            displayName.isNotBlank() &&
                            displayName.trim() != profile?.displayName,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.setup_save_profile)) }
                    Text(
                        text = if (profile == null) {
                            stringResource(R.string.setup_profile_preparing)
                        } else {
                            stringResource(R.string.setup_local_device_id, profile!!.deviceId.take(8))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SetupSection(stringResource(R.string.setup_identity_section)) {
                SetupRowContent {
                    if (deviceIdentity != null) {
                        val protectionLabel = stringResource(
                            when (keySecurityLevel) {
                                DeviceKeySecurityLevel.SOFTWARE -> R.string.setup_protection_software
                                DeviceKeySecurityLevel.TRUSTED_ENVIRONMENT ->
                                    R.string.setup_protection_trusted_environment
                                DeviceKeySecurityLevel.STRONGBOX -> R.string.setup_protection_strongbox
                                DeviceKeySecurityLevel.UNKNOWN, null -> R.string.setup_protection_unknown
                            }
                        )
                        Text(
                            stringResource(R.string.setup_public_key_id, deviceIdentity!!.keyId.take(16)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            stringResource(R.string.setup_key_protection, protectionLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            stringResource(R.string.setup_identity_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            identityError ?: stringResource(R.string.setup_identity_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NeuButton(
                            onClick = {
                                isCreatingIdentity = true
                                coroutineScope.launch {
                                    try {
                                        deviceIdentity = deviceKeyManager.createPublicIdentity()
                                        identityError = null
                                        keySecurityLevel = runCatching {
                                            keySecurityInfoProvider.getSecurityLevel()
                                        }.getOrNull()
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.setup_identity_created)
                                        )
                                    } catch (failure: DeviceKeyManagerException) {
                                        identityError = when (failure) {
                                            is DeviceKeyManagerException.IdentityAlreadyExists ->
                                                context.getString(R.string.setup_identity_exists)
                                            is DeviceKeyManagerException.KeyMaterialMissing,
                                            is DeviceKeyManagerException.KeyInvalidated,
                                            is DeviceKeyManagerException.CorruptKeyMaterial ->
                                                context.getString(
                                                    R.string.setup_identity_needs_recovery_no_replace
                                                )
                                            else -> context.getString(R.string.setup_identity_create_failed)
                                        }
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } catch (_: Exception) {
                                        identityError = context.getString(R.string.setup_identity_create_failed)
                                        snackbarHostState.showSnackbar(identityError!!)
                                    } finally {
                                        isCreatingIdentity = false
                                    }
                                }
                            },
                            enabled = !isCreatingIdentity && identityError == null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    if (isCreatingIdentity) R.string.setup_creating_identity
                                    else R.string.setup_create_identity
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
