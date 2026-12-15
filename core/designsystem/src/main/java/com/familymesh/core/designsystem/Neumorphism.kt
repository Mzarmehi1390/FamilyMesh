package com.familymesh.core.designsystem

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Neomorphism: a surface keeps the background colour and gets its depth from
 * two soft, offset shadows — a light one under the top-start edge and a dark
 * one under the bottom-end edge — so the element looks pressed out of the page
 * instead of floating above it. A pressed surface takes the inset look: the
 * same shadows turn inward, so the edges appear to sink into the page.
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
    // The dark flag is the app's own choice (LocalDarkTheme), not the
    // system's: an in-app dark theme on a light system must still draw dark
    // shadows, or every edge glows white and stings the eyes.
    val dark = LocalDarkTheme.current
    // The shadows stay in the palette: a slightly lighter blue-grey for the
    // lit edge and a near-black for the shaded edge in dark mode; in light
    // mode white and a soft cool grey close to the page colour, so the dark
    // edge reads as depth, not as a hard outline that stings the eyes.
    val lightShadow = if (dark) Color(0xFF2E4156) else Color(0xFFFFFFFF)
    val darkShadow = if (dark) Color(0xFF111C27) else Color(0xFFD5DBE2)
    val surfaceArgb = color.toArgb()
    return this.drawBehind {
        drawNeuShape(shape, elevation, pressed, lightShadow, darkShadow, surfaceArgb)
    }
}

private fun DrawScope.drawNeuShape(
    shape: Shape,
    elevation: Dp,
    pressed: Boolean,
    lightShadow: Color,
    darkShadow: Color,
    surfaceArgb: Int,
) {
    val distance = elevation.toPx()
    if (distance <= 0f || size.width <= 0f || size.height <= 0f) {
        return
    }
    val path = shape.toAndroidPath(this)
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(distance * 1.2f, BlurMaskFilter.Blur.NORMAL)
        }
        val offset = distance * 0.6f
        fun drawShadow(shadowColor: Color, dx: Float, dy: Float) {
            shadow.color = shadowColor.toArgb()
            native.save()
            native.translate(dx, dy)
            native.drawPath(path, shadow)
            native.restore()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = surfaceArgb
        }
        if (pressed) {
            // Inset: fill first, then shade the inner edges with the shadows
            // clipped to the shape, so the surface looks sunk rather than flat.
            native.drawPath(path, fill)
            native.save()
            native.clipPath(path)
            drawShadow(darkShadow, -offset, -offset)
            drawShadow(lightShadow, offset, offset)
            native.restore()
        } else {
            drawShadow(lightShadow, -offset, -offset)
            drawShadow(darkShadow, offset, offset)
            native.drawPath(path, fill)
        }
    }
}

private fun Shape.toAndroidPath(scope: DrawScope): android.graphics.Path {
    val outline = createOutline(scope.size, scope.layoutDirection, scope)
    val composePath = when (outline) {
        is Outline.Generic -> outline.path
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
    }
    return composePath.asAndroidPath()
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
 * while dropping Material's container and ripple: pressing sinks the slab
 * inward instead. The content keeps reading `LocalContentColor`, so a `Text`
 * inside stays legible on the accent colour without every call site naming a
 * colour.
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "neuButtonScale",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .then(
                if (enabled) {
                    Modifier.neuRaised(
                        shape = shape,
                        elevation = if (pressed) elevation / 2 else elevation,
                        color = color,
                        pressed = pressed,
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant, shape)
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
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
