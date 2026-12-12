package com.familymesh.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.familymesh.core.designsystem.FontAwesomeSolid
import com.familymesh.core.designsystem.MeshIcons

/**
 * One selectable choice drawn like the rest of the app: the check comes from
 * Font Awesome, not from a raw glyph, and it sits before the label only when
 * the choice is the selected one.
 */
@Composable
fun SelectedText(
    text: String,
    selected: Boolean,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (selected) {
            Text(
                text = MeshIcons.Check,
                fontFamily = FontAwesomeSolid,
                style = style,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = style)
    }
}
