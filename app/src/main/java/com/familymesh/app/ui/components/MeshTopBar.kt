package com.familymesh.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familymesh.app.R
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons

/**
 * The bar every screen shares: a title, an optional back affordance on the
 * leading edge, and an optional trailing control.
 *
 * It is deliberately one row with no gradient or image, so the family name and
 * the screen title sit where a chat's title sits.
 */
@Composable
fun MeshTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onOpenSetup: (() -> Unit)? = null,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (onBack == null) 16.dp else 2.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                TopBarGlyph(
                    glyph = MeshIcons.Back,
                    description = stringResource(R.string.back),
                    fontSize = 18.sp,
                    onClick = onBack,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (onBack == null) 0.dp else 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onOpenSetup != null) {
                TopBarGlyph(
                    glyph = MeshIcons.Settings,
                    description = stringResource(R.string.settings),
                    fontSize = 18.sp,
                    onClick = onOpenSetup,
                )
            }
        }
    }
}

@Composable
private fun TopBarGlyph(
    glyph: String,
    description: String,
    fontSize: TextUnit,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            fontFamily = FontAwesomeSolid,
            fontSize = fontSize,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
