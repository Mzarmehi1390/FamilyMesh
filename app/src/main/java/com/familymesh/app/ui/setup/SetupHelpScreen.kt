package com.familymesh.app.ui.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.familymesh.app.R

/**
 * The about-and-help screen: what the app is, how two people connect, how a
 * chat works, and what the app does not do. A new user reads this once and
 * then knows every step the technical screens ask for.
 */
@Composable
fun SetupHelpScreen(onBack: () -> Unit) {
    SetupScreen(
        title = stringResource(R.string.help_title),
        onBack = onBack,
    ) { innerPadding ->
        SetupColumn(innerPadding) {
            SetupSection(stringResource(R.string.help_what_section)) {
                SetupRowContent {
                    HelpParagraph(stringResource(R.string.help_what_text))
                    HelpParagraph(stringResource(R.string.help_what_no_server))
                }
            }

            SetupSection(stringResource(R.string.help_connect_section)) {
                SetupRowContent {
                    HelpStep(
                        1,
                        stringResource(R.string.help_connect_step1),
                    )
                    HelpStep(2, stringResource(R.string.help_connect_step2))
                    HelpStep(3, stringResource(R.string.help_connect_step3))
                    HelpStep(4, stringResource(R.string.help_connect_step4))
                    HelpStep(5, stringResource(R.string.help_connect_step5))
                    HelpStep(6, stringResource(R.string.help_connect_step6))
                    HelpParagraph(stringResource(R.string.help_connect_note))
                }
            }

            SetupSection(stringResource(R.string.help_chat_section)) {
                SetupRowContent {
                    HelpParagraph(stringResource(R.string.help_chat_text))
                    HelpParagraph(stringResource(R.string.help_chat_attachments))
                }
            }

            SetupSection(stringResource(R.string.help_security_section)) {
                SetupRowContent {
                    HelpParagraph(stringResource(R.string.help_security_text))
                    HelpParagraph(stringResource(R.string.help_security_fingerprint))
                }
            }

            SetupSection(stringResource(R.string.help_limits_section)) {
                SetupRowContent {
                    HelpParagraph(stringResource(R.string.help_limits_text))
                }
            }
        }
    }
}

/** One body paragraph of the guide. */
@Composable
private fun HelpParagraph(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** One numbered step of the connect guide. */
@Composable
private fun HelpStep(number: Int, text: String) {
    Text(
        text = stringResource(R.string.help_step_row, number) + " " + text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    )
}
