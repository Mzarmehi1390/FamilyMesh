package com.familymesh.app.ui.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.familymesh.app.R
import com.familymesh.core.common.domain.AppLockRepository
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The gate the app opens on while the lock is on (ADR 0033).
 *
 * Nothing behind it is shown until the PIN verifies: the lock covers the chat
 * list, the conversations, and the setup screens.
 */
@Composable
fun AppLockScreen(onUnlocked: () -> Unit) {
    val repository: AppLockRepository = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("FamilyMesh", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.lock_unlock_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { value ->
                    pin = value.filter { it.isDigit() }.take(12)
                    error = null
                },
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                label = { Text(stringResource(R.string.lock_pin_hint)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )
            Button(
                onClick = {
                    checking = true
                    coroutineScope.launch {
                        error = when {
                            pin.length < 6 -> context.getString(R.string.lock_short_pin)
                            repository.verifyPin(pin) -> {
                                onUnlocked()
                                null
                            }
                            else -> context.getString(R.string.lock_wrong_pin)
                        }
                        checking = false
                    }
                },
                enabled = pin.length >= 6 && !checking,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) { Text(stringResource(R.string.lock_unlock)) }
            error?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            Text(
                stringResource(R.string.lock_no_recovery),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}
