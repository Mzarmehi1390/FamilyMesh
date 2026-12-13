package com.familymesh.app.ui.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.ui.components.MeshTopBar
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.NeuSurface

/** The setup destinations, one screen each. */
enum class SetupRoute {
    FAMILIES,
    ENROLLMENT,
    OWNER,
    FINALIZE,
    DEVICE,
    PRIVACY,
    LOCK,
    HELP,
}

/**
 * Setup as a settings list: one row per task, and every step on a screen of its
 * own, the way a chat app keeps its technical work out of the conversation.
 */
@Composable
fun SetupSettingsScreen(onBack: () -> Unit) {
    var route by remember { mutableStateOf<SetupRoute?>(null) }
    when (route) {
        null -> SetupRoot(onOpen = { route = it }, onBack = onBack)
        SetupRoute.FAMILIES -> SetupFamiliesScreen(onBack = { route = null })
        SetupRoute.ENROLLMENT -> SetupEnrollmentScreen(onBack = { route = null })
        SetupRoute.OWNER -> SetupOwnerScreen(onBack = { route = null })
        SetupRoute.FINALIZE -> SetupFinalizeScreen(onBack = { route = null })
        SetupRoute.DEVICE -> SetupDeviceScreen(onBack = { route = null })
        SetupRoute.PRIVACY -> SetupPrivacyScreen(onBack = { route = null })
        SetupRoute.LOCK -> SetupLockScreen(onBack = { route = null })
        SetupRoute.HELP -> SetupHelpScreen(onBack = { route = null })
    }
}

@Composable
private fun SetupRoot(onOpen: (SetupRoute) -> Unit, onBack: () -> Unit) {
    SetupScreen(title = stringResource(R.string.nav_setup), onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(vertical = 8.dp),
        ) {
            SetupSection(title = stringResource(R.string.setup_root_start_section)) {
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_help),
                    subtitle = stringResource(R.string.setup_row_help_sub),
                    onClick = { onOpen(SetupRoute.HELP) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_families),
                    subtitle = stringResource(R.string.setup_row_families_sub),
                    onClick = { onOpen(SetupRoute.FAMILIES) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_enrollment),
                    subtitle = stringResource(R.string.setup_row_enrollment_sub),
                    onClick = { onOpen(SetupRoute.ENROLLMENT) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.lock_row_title),
                    subtitle = stringResource(R.string.lock_row_sub),
                    onClick = { onOpen(SetupRoute.LOCK) },
                )
            }
            SetupSection(title = stringResource(R.string.setup_root_advanced_section)) {
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_owner),
                    subtitle = stringResource(R.string.setup_row_owner_sub),
                    onClick = { onOpen(SetupRoute.OWNER) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_finalize),
                    subtitle = stringResource(R.string.setup_row_finalize_sub),
                    onClick = { onOpen(SetupRoute.FINALIZE) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_device),
                    subtitle = stringResource(R.string.setup_row_device_sub),
                    onClick = { onOpen(SetupRoute.DEVICE) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_privacy),
                    subtitle = stringResource(R.string.setup_row_privacy_sub),
                    onClick = { onOpen(SetupRoute.PRIVACY) },
                )
            }
        }
    }
}

/** A screen of the setup flow: the shared bar above one scrollable column. */
@Composable
fun SetupScreen(
    title: String,
    onBack: (() -> Unit)?,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            if (onBack == null) {
                MeshTopBar(title = title)
            } else {
                MeshTopBar(title = title, onBack = onBack)
            }
        },
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding -> content(innerPadding) }
}

/** A titled group of rows, the way a settings list groups its entries. */
@Composable
fun SetupSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
        )
        NeuSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            elevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

/** One setup row that opens another screen. */
@Composable
fun SetupNavigationRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = MeshIcons.Chevron,
            fontFamily = FontAwesomeSolid,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The padded body of one settings row, holding controls rather than a title. */
@Composable
fun SetupRowContent(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** A label and its value on one line, for the statements a screen makes. */
@Composable
fun SetupInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The scrollable body every setup sub-screen uses. */
@Composable
fun SetupColumn(
    innerPadding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(innerPadding)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}
