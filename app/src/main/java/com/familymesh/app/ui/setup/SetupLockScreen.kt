package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.core.common.domain.AppLockRepository
import kotlinx.coroutines.launch
import com.familymesh.core.designsystem.NeuButton
import org.koin.compose.koinInject

/**
 * Turns the app lock on or off on this installation (ADR 0033).
 *
 * The screen states the cost of the lock: the PIN is not recoverable, because
 * only its salted hash is stored.
 */
@Composable
fun SetupLockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val repository: AppLockRepository = koinInject()
    val enabled by repository.observeEnabled().collectAsState(initial = false)
    val biometricEnabled by repository.observeBiometricEnabled().collectAsState(initial = false)
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    SetupScreen(
        title = stringResource(R.string.lock_row_title),
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.lock_row_title)) {
                SetupRowContent {
                    Text(
                        text = stringResource(
                            if (enabled) R.string.lock_row_sub_enabled else R.string.lock_row_sub_disabled
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.lock_no_recovery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (enabled) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.lock_biometric_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            androidx.compose.material3.Switch(
                                checked = biometricEnabled,
                                onCheckedChange = { on -> coroutineScope.launch { repository.setBiometricEnabled(on) } },
                            )
                        }
                        Text(
                            text = stringResource(R.string.lock_biometric_toggle_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NeuButton(
                            onClick = {
                                isSaving = true
                                coroutineScope.launch {
                                    repository.clearPin()
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.lock_removed)
                                    )
                                    isSaving = false
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) { Text(stringResource(R.string.lock_remove)) }
                    } else {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter { digit -> digit.isDigit() }.take(12) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.lock_pin_hint)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                        )
                        OutlinedTextField(
                            value = confirmation,
                            onValueChange = {
                                confirmation = it.filter { digit -> digit.isDigit() }.take(12)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.lock_set_confirm)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                        )
                        NeuButton(
                            onClick = {
                                isSaving = true
                                coroutineScope.launch {
                                    val message = when {
                                        pin.length < 6 ->
                                            context.getString(R.string.lock_short_pin)
                                        pin != confirmation ->
                                            context.getString(R.string.lock_set_mismatch)
                                        repository.setPin(pin) ->
                                            context.getString(R.string.lock_set_done)
                                        else -> context.getString(R.string.lock_short_pin)
                                    }
                                    snackbarHostState.showSnackbar(message)
                                    pin = ""
                                    confirmation = ""
                                    isSaving = false
                                }
                            },
                            enabled = pin.length >= 6 && confirmation.isNotBlank() && !isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.lock_set_action)) }
                    }
                }
            }
        }
    }
}
