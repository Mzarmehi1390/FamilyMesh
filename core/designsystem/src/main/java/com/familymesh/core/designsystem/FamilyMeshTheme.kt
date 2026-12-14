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

/**
 * Font Awesome 6 Free Solid, shipped as a font so an icon is one glyph rather
 * than an extra dependency. The font is CC BY 4.0; see
 * https://fontawesome.com/license/free for the attribution the license asks for.
 */
val FontAwesomeSolid = FontFamily(Font(R.font.fa_solid_900))

/** The Font Awesome code points this app draws, one glyph each. */
object MeshIcons {
    const val Back = "\uF104"
    const val Chevron = "\uF105"
    const val Close = "\uF00D"
    const val Settings = "\uF013"
    const val Menu = "\uF142"
    const val Search = "\uF002"
    const val Plus = "\uF067"
    const val Send = "\uF1D8"
    const val Chats = "\uF086"
    const val Invitations = "\uF0E0"
    const val Check = "\uF00C"
    const val Checks = "\uF560"
    const val Clock = "\uF017"
    const val Fail = "\uF06A"
    const val Lock = "\uF023"
    const val User = "\uF007"
    const val Users = "\uF0C0"
    const val Shield = "\uF3ED"
    const val Key = "\uF084"
    const val Copy = "\uF0C5"
    const val Info = "\uF05A"
    const val Radio = "\uF1EB"
    const val Paperclip = "\uF0C6"
    const val Image = "\uF03E"
    const val File = "\uF016"
    const val Microphone = "\uF130"
    const val Play = "\uF04B"
    const val Pause = "\uF04C"
    const val Qr = "\uF029"
}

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
    primary = Color(0xFF6AB2F2),
    onPrimary = Color(0xFF0C2438),
    primaryContainer = Color(0xFF31577A),
    onPrimaryContainer = Color(0xFFDCEEFF),
    secondary = Color(0xFF8CC8F5),
    onSecondary = Color(0xFF0C2438),
    background = Color(0xFF1A2533),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF22303E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF2A3846),
    onSurfaceVariant = Color(0xFFA2B2C0),
    outline = Color(0xFF3A4A5A),
    outlineVariant = Color(0xFF2F3E4C),
    error = Color(0xFFFF7A72),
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
    bubbleIncoming = Color(0xFF26343F),
    bubbleOutgoing = Color(0xFF2B5278),
    onBubble = Color(0xFFF1F5F9),
    bubbleTextSecondary = Color(0xFFA8B8C6),
    checkDelivered = Color(0xFF7BC6FF),
    online = Color(0xFF4ED6A0),
    composer = Color(0xFF22303E),
    dateChip = Color(0xCC22303E),
    onDateChip = Color(0xFFBCCBD8),
    wallpaperStart = Color(0xFF1A2533),
    wallpaperEnd = Color(0xFF1E2B38),
)

/** Rounded on three corners with a sharper inner corner, like a chat bubble. */
val BubbleShapeIncoming = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 20.dp,
    bottomStart = 6.dp,
)
val BubbleShapeOutgoing = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomEnd = 6.dp,
    bottomStart = 20.dp,
)
val ComposerShape = RoundedCornerShape(28.dp)
val AvatarShape = CircleShape

private val FamilyMeshShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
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

/**
 * Whether the app is drawing its dark palette — the app's own choice, not the
 * system's. Surfaces and shadows must follow this, so an in-app dark theme on
 * a light system still draws dark shadows.
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** Applies the light or dark FamilyMesh theme, including its chat colors. */
@Composable
fun FamilyMeshTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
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
