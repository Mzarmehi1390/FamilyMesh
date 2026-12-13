package com.familymesh.app.ui.welcome

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.core.common.domain.AppearanceSettings
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons
import com.familymesh.core.designsystem.NeuButton
import com.familymesh.core.designsystem.NeuSurface
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The welcome screen: what the app is, and the two choices the user makes
 * before anything else — the language and the theme. It shows once, on the
 * first run, and the same choices stay available in settings.
 */
@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val appearance: AppearanceSettings = koinInject()
    val coroutineScope = rememberCoroutineScope()
    val language by appearance.observeLanguage()
        .collectAsState(initial = AppearanceSettings.LANGUAGE_FA)
    val themeMode by appearance.observeThemeMode()
        .collectAsState(initial = AppearanceSettings.THEME_SYSTEM)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val entrance by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(500),
        label = "welcomeEntrance",
    )
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = entrance
                    translationY = (1f - entrance) * 90f
                },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = MeshIcons.Users,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 34.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "FamilyMesh",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.welcome_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(30.dp))
            WelcomeLabel(stringResource(R.string.welcome_language))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // A language's name is written in that language, so the two
                // labels do not translate.
                WelcomeCard(
                    text = "فارسی",
                    selected = language == AppearanceSettings.LANGUAGE_FA,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope.launch { appearance.setLanguage(AppearanceSettings.LANGUAGE_FA) }
                    },
                )
                WelcomeCard(
                    text = "English",
                    selected = language == AppearanceSettings.LANGUAGE_EN,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope.launch { appearance.setLanguage(AppearanceSettings.LANGUAGE_EN) }
                    },
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            WelcomeLabel(stringResource(R.string.welcome_theme))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeChip(
                    label = stringResource(R.string.theme_system),
                    selected = themeMode == AppearanceSettings.THEME_SYSTEM,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope.launch { appearance.setThemeMode(AppearanceSettings.THEME_SYSTEM) }
                    },
                )
                ThemeChip(
                    label = stringResource(R.string.theme_light),
                    selected = themeMode == AppearanceSettings.THEME_LIGHT,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope.launch { appearance.setThemeMode(AppearanceSettings.THEME_LIGHT) }
                    },
                )
                ThemeChip(
                    label = stringResource(R.string.theme_dark),
                    selected = themeMode == AppearanceSettings.THEME_DARK,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope.launch { appearance.setThemeMode(AppearanceSettings.THEME_DARK) }
                    },
                )
            }
            Spacer(modifier = Modifier.height(34.dp))
            NeuButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.welcome_start),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun WelcomeLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun WelcomeCard(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "welcomeCardScale",
    )
    NeuSurface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .scale(scale)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        elevation = if (selected) 8.dp else 5.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = MeshIcons.Check,
                    fontFamily = FontAwesomeSolid,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "themeChipScale",
    )
    NeuSurface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = CircleShape,
        elevation = 4.dp,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                modifier = Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
