package com.familymesh.app.ui.lock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.familymesh.app.R
import com.familymesh.core.common.domain.AppLockRepository
import com.familymesh.core.designsystem.NeuSurface
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The gate the app opens on while the lock is on (ADR 0033).
 *
 * Nothing behind it is shown until the PIN verifies or the enrolled biometrics
 * verify, when the user turned biometric unlock on. The lock covers the chat
 * list, the conversations, and the setup screens.
 */
@Composable
fun AppLockScreen(onUnlocked: () -> Unit) {
    val repository: AppLockRepository = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    // The activity, not the locale-wrapped context: the biometric prompt can
    // only host on the FragmentActivity itself.
    val activity = LocalActivity.current as? FragmentActivity
    val biometricEnabled by repository.observeBiometricEnabled().collectAsState(initial = false)
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    // One attempt on the gate, and the fingerprint button repeats it; the PIN
    // field stays the fallback either way.
    fun authenticateOnce() {
        val fragmentActivity = activity ?: return
        val manager = BiometricManager.from(fragmentActivity)
        if (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) !=
            BiometricManager.BIOMETRIC_SUCCESS
        ) {
            return
        }
        val prompt = BiometricPrompt(
            fragmentActivity,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        return
                    }
                    error = context.getString(R.string.lock_biometric_failed)
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(context.getString(R.string.lock_biometric_title))
            .setNegativeButtonText(context.getString(R.string.lock_biometric_negative))
            .build()
        runCatching { prompt.authenticate(info) }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) authenticateOnce()
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // The gate is drawn outside the Scaffold, so on Android 15's
                // edge-to-edge layout it must clear the system bars itself.
                .systemBarsPadding()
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
                // The PIN is digits only; the numeric pad is the right
                // keyboard for it, not the full text keyboard.
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
                ),
            )
            NeuSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = pin.length >= 6 && !checking) {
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
                shape = MaterialTheme.shapes.medium,
                elevation = 6.dp,
                color = if (pin.length >= 6) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.lock_unlock),
                        modifier = Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            if (biometricEnabled) {
                OutlinedButton(
                    onClick = { authenticateOnce() },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(stringResource(R.string.lock_biometric_title)) }
            }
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
