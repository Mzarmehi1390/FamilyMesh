package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.familymesh.app.R

/**
 * What this build does and does not do, stated on the screen rather than
 * promised somewhere else.
 */
@Composable
fun SetupPrivacyScreen(onBack: () -> Unit) {
    SetupScreen(title = stringResource(R.string.setup_row_privacy), onBack = onBack) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.setup_privacy_section)) {
                SetupRowContent {
                    SetupInfoRow(
                        stringResource(R.string.setup_privacy_platform_label),
                        stringResource(R.string.setup_privacy_platform_value),
                    )
                    SetupInfoRow(
                        stringResource(R.string.setup_privacy_storage_label),
                        stringResource(R.string.setup_privacy_storage_value),
                    )
                    SetupInfoRow(
                        stringResource(R.string.setup_privacy_network_label),
                        stringResource(R.string.setup_privacy_network_value),
                    )
                    SetupInfoRow(
                        stringResource(R.string.setup_privacy_crypto_label),
                        stringResource(R.string.setup_privacy_crypto_value),
                    )
                    Text(
                        stringResource(R.string.setup_footer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
