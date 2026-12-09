package com.familymesh.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The Persian-first typeface the whole app is drawn in. */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3390EC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEBFA),
    onPrimaryContainer = Color(0xFF0B3B63),
    secondary = Color(0xFF4FAEFF),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F4F7),
    onBackground = Color(0xFF1A1D21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1D21),
    surfaceVariant = Color(0xFFF5F6F8),
    onSurfaceVariant = Color(0xFF6E7781),
    outline = Color(0xFFD7DBE0),
    outlineVariant = Color(0xFFE8EBEF),
    error = Color(0xFFE0453E),
    onError = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EB5F7),
    onPrimary = Color(0xFF06253C),
    primaryContainer = Color(0xFF163A57),
    onPrimaryContainer = Color(0xFFD6ECFF),
    secondary = Color(0xFF84C6FF),
    onSecondary = Color(0xFF06253C),
    background = Color(0xFF0E1621),
    onBackground = Color(0xFFEAF1F7),
    surface = Color(0xFF17212B),
    onSurface = Color(0xFFEAF1F7),
    surfaceVariant = Color(0xFF1E2B38),
    onSurfaceVariant = Color(0xFF93A3AF),
    outline = Color(0xFF2A3948),
    outlineVariant = Color(0xFF202D3A),
    error = Color(0xFFFF6B63),
    onError = Color(0xFF2B0B08),
)

/** The colors a chat needs beyond the Material scheme. */
data class ChatColors(
    val bubbleIncoming: Color,
    val bubbleOutgoing: Color,
    val onBubble: Color,
    val bubbleTextSecondary: Color,
    val checkDelivered: Color,
    val online: Color,
    val composer: Color,
    val dateChip: Color,
    val onDateChip: Color,
    val wallpaperStart: Color,
    val wallpaperEnd: Color,
)

private val LightChatColors = ChatColors(
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleOutgoing = Color(0xFFEFFDDE),
    onBubble = Color(0xFF16191D),
    bubbleTextSecondary = Color(0xFF7C8A93),
    checkDelivered = Color(0xFF3390EC),
    online = Color(0xFF31C48D),
    composer = Color(0xFFF5F6F8),
    dateChip = Color(0xE6FFFFFF),
    onDateChip = Color(0xFF6E7781),
    wallpaperStart = Color(0xFFE9EFF5),
    wallpaperEnd = Color(0xFFE2EAF2),
)

private val DarkChatColors = ChatColors(
    bubbleIncoming = Color(0xFF182533),
    bubbleOutgoing = Color(0xFF2B5278),
    onBubble = Color(0xFFEAF1F7),
    bubbleTextSecondary = Color(0xFF9FB0BF),
    checkDelivered = Color(0xFF7BC6FF),
    online = Color(0xFF4ED6A0),
    composer = Color(0xFF17212B),
    dateChip = Color(0xB8162736),
    onDateChip = Color(0xFFB6C4D0),
    wallpaperStart = Color(0xFF0E1621),
    wallpaperEnd = Color(0xFF111C28),
)

/** Rounded on three corners with a sharper inner corner, like a chat bubble. */
val BubbleShapeIncoming = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomEnd = 18.dp,
    bottomStart = 4.dp,
)
val BubbleShapeOutgoing = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomEnd = 4.dp,
    bottomStart = 18.dp,
)
val ComposerShape = RoundedCornerShape(24.dp)
val AvatarShape = CircleShape

private val FamilyMeshShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val FamilyMeshTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Vazirmatn, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp,
    ),
)

private val LocalChatColors = staticCompositionLocalOf { LightChatColors }

/** Applies the light or dark FamilyMesh theme, including its chat colors. */
@Composable
fun FamilyMeshTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalChatColors provides if (darkTheme) DarkChatColors else LightChatColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = FamilyMeshTypography,
            shapes = FamilyMeshShapes,
            content = content,
        )
    }
}

/** Reads the chat colors that the Material scheme does not carry. */
val chatColors: ChatColors
    @Composable get() = LocalChatColors.current
