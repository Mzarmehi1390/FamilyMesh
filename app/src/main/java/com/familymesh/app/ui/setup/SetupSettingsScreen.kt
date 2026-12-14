package com.familymesh.app.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.app.ui.components.MeshTopBar
import com.familymesh.core.common.domain.AppearanceSettings
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.NeuSurface
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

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
fun SetupSettingsScreen(
    onBack: () -> Unit,
    onOpenPairing: () -> Unit = {},
    onOpenInvitations: () -> Unit = {},
) {
    var route by remember { mutableStateOf<SetupRoute?>(null) }
    when (route) {
        null -> SetupRoot(
            onOpen = { route = it },
            onOpenPairing = onOpenPairing,
            onOpenInvitations = onOpenInvitations,
            onBack = onBack,
        )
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
private fun SetupRoot(
    onOpen: (SetupRoute) -> Unit,
    onOpenPairing: () -> Unit,
    onOpenInvitations: () -> Unit,
    onBack: () -> Unit,
) {
    val appearance: AppearanceSettings = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val language by appearance.observeLanguage()
        .collectAsState(initial = AppearanceSettings.LANGUAGE_FA)
    val themeMode by appearance.observeThemeMode()
        .collectAsState(initial = AppearanceSettings.THEME_SYSTEM)
    var languageDialog by remember { mutableStateOf(false) }
    var themeDialog by remember { mutableStateOf(false) }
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
                    title = stringResource(R.string.pairing_title),
                    subtitle = stringResource(R.string.pairing_role_title),
                    onClick = onOpenPairing,
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_help),
                    subtitle = stringResource(R.string.setup_row_help_sub),
                    onClick = { onOpen(SetupRoute.HELP) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.setup_row_device),
                    subtitle = stringResource(R.string.setup_row_device_sub),
                    onClick = { onOpen(SetupRoute.DEVICE) },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.lock_row_title),
                    subtitle = stringResource(R.string.lock_row_sub),
                    onClick = { onOpen(SetupRoute.LOCK) },
                )
            }
            SetupSection(title = stringResource(R.string.appearance_section)) {
                SetupNavigationRow(
                    title = stringResource(R.string.appearance_row_language),
                    // A language's name is written in that language, so the
                    // two labels do not translate.
                    subtitle = if (language == AppearanceSettings.LANGUAGE_EN) "English" else "فارسی",
                    onClick = { languageDialog = true },
                )
                SetupNavigationRow(
                    title = stringResource(R.string.appearance_row_theme),
                    subtitle = stringResource(
                        when (themeMode) {
                            AppearanceSettings.THEME_LIGHT -> R.string.theme_light
                            AppearanceSettings.THEME_DARK -> R.string.theme_dark
                            else -> R.string.theme_system
                        },
                    ),
                    onClick = { themeDialog = true },
                )
            }
            // The manual ceremony folds away: the everyday surface is the chat
            // list, one chat, and the + button, not six technical screens.
            SetupAdvancedSection(title = stringResource(R.string.setup_root_advanced_section)) {
                SetupNavigationRow(
                    title = stringResource(R.string.nav_invitations),
                    subtitle = stringResource(R.string.setup_row_invitations_sub),
                    onClick = onOpenInvitations,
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
                    title = stringResource(R.string.setup_row_privacy),
                    subtitle = stringResource(R.string.setup_row_privacy_sub),
                    onClick = { onOpen(SetupRoute.PRIVACY) },
                )
            }
        }
    }
    if (languageDialog) {
        AppearanceDialog(
            title = stringResource(R.string.appearance_row_language),
            options = listOf(
                "فارسی" to AppearanceSettings.LANGUAGE_FA,
                "English" to AppearanceSettings.LANGUAGE_EN,
            ),
            selected = language,
            onSelect = { value ->
                languageDialog = false
                coroutineScope.launch { appearance.setLanguage(value) }
            },
            onDismiss = { languageDialog = false },
        )
    }
    if (themeDialog) {
        AppearanceDialog(
            title = stringResource(R.string.appearance_row_theme),
            options = listOf(
                stringResource(R.string.theme_system) to AppearanceSettings.THEME_SYSTEM,
                stringResource(R.string.theme_light) to AppearanceSettings.THEME_LIGHT,
                stringResource(R.string.theme_dark) to AppearanceSettings.THEME_DARK,
            ),
            selected = themeMode,
            onSelect = { value ->
                themeDialog = false
                coroutineScope.launch { appearance.setThemeMode(value) }
            },
            onDismiss = { themeDialog = false },
        )
    }
}

/** One choice dialog: a radio list; picking a row saves and closes. */
@Composable
private fun AppearanceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                options.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.setup_cancel)) }
        },
    )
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

/**
 * A titled group whose rows stay folded behind one header row: the everyday
 * screens keep the front of the settings list, and the manual ceremony opens
 * only when it is asked for.
 */
@Composable
fun SetupAdvancedSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val chevronTurn by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "advancedChevron",
    )
    NeuSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        shape = MaterialTheme.shapes.large,
        elevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.large)
                .clickable(onClickLabel = stringResource(R.string.setup_advanced_toggle)) {
                    expanded = !expanded
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = MeshIcons.Chevron,
                fontFamily = FontAwesomeSolid,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // The glyph is mirrored for the mirrored layout, so the turn
                // reads downward in both directions.
                modifier = Modifier.graphicsLayer {
                    rotationZ = chevronTurn
                    scaleX = if (rtl) -1f else 1f
                },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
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
