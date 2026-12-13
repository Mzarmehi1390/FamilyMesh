package com.familymesh.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

/**
 * Neomorphism: a surface keeps the background colour and gets its depth from a
 * light shadow on one side and a dark shadow on the other, so the element looks
 * pressed out of the page instead of floating above it.
 *
 * It is a drawing style, nothing more: it does not change what a control does,
 * and every control keeps its accessible label and its touch target.
 */
@Composable
fun Modifier.neuRaised(
    shape: Shape = MaterialTheme.shapes.large,
    elevation: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.surface,
    pressed: Boolean = false,
): Modifier {
    val dark = isSystemInDarkTheme()
    val lightShadow = if (dark) {
        Color.White.copy(alpha = 0.18f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }
    val darkShadow = if (dark) {
        Color.Black.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    }
    return this
        .shadow(
            elevation = if (pressed) elevation / 3 else elevation,
            shape = shape,
            clip = false,
            ambientColor = lightShadow,
            spotColor = darkShadow,
        )
        .background(if (pressed) MaterialTheme.colorScheme.surfaceVariant else color, shape)
}

/** A neomorphic container, for a row, a card, a bubble, or a bar. */
@Composable
fun NeuSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    elevation: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.surface,
    pressed: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.neuRaised(
            shape = shape,
            elevation = elevation,
            color = color,
            pressed = pressed,
        ),
        content = content,
    )
}

/** A neomorphic square control, the shape a glyph button or an avatar takes. */
@Composable
fun NeuIconSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    elevation: Dp = 6.dp,
    color: Color = MaterialTheme.colorScheme.surface,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.neuRaised(shape = shape, elevation = elevation, color = color),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * A raised button, the shape a screen's primary action takes.
 *
 * It is [neuRaised] with the click on top, so it keeps Material's 48 dp target
 * and its pressed state while dropping Material's container. The content keeps
 * reading `LocalContentColor`, so a `Text` inside stays legible on the accent
 * colour without every call site naming a colour.
 */
@Composable
fun NeuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = MaterialTheme.shapes.large,
    elevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(
                if (enabled) {
                    Modifier.neuRaised(shape = shape, elevation = elevation, color = color)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape)
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ) {
            content()
        }
    }
}
