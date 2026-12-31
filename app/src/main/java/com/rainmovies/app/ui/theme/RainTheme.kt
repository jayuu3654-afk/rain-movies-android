package com.rainmovies.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rainmovies.domain.model.ThemeMode

// Echo Music OLED + Apple TV+ + Nothing Monochrome color tokens
val RainBlue = Color(0xFF2997FF)
val RainEmerald = Color(0xFF34D399)
val RainAmber = Color(0xFFFBBF24)
val RainRed = Color(0xFFEF4444)
val NothingRed = Color(0xFFD71921)

val PureBlack = Color(0xFF000000)
val CharcoalSurface = Color(0xFF0E0E12)
val GlassBg = Color(0xFF17171C)
val GlassBorder = Color(0x1FFFFFFF)
val NothingCard = Color(0xFF111111)
val NothingCardElevated = Color(0xFF1C1C1E)
val NothingBorder = Color(0xFF2A2A2D)
val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFF9A9AA3)
val NothingMuted = Color(0xFF8E8E93)

val LocalRainThemeMode = staticCompositionLocalOf { ThemeMode.OLED }
val LocalIsNothingTheme = staticCompositionLocalOf { false }

private val RainTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        letterSpacing = (-0.8).sp,
        lineHeight = 34.sp,
        color = TextPrimary,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.4).sp,
        color = TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = TextPrimary,
    ),
)

@Composable
fun RainMoviesTheme(
    pureBlackOled: Boolean = true,
    themeMode: String = if (pureBlackOled) "oled" else "charcoal",
    content: @Composable () -> Unit,
) {
    val resolvedMode = when (themeMode.lowercase()) {
        "nothing" -> ThemeMode.NOTHING
        "charcoal" -> ThemeMode.CHARCOAL
        "oled" -> ThemeMode.OLED
        else -> if (pureBlackOled) ThemeMode.OLED else ThemeMode.CHARCOAL
    }
    val isNothing = resolvedMode == ThemeMode.NOTHING

    val colors = when (resolvedMode) {
        ThemeMode.NOTHING -> darkColorScheme(
            primary = Color.White,
            onPrimary = PureBlack,
            secondary = NothingRed,
            onSecondary = Color.White,
            background = PureBlack,
            onBackground = Color.White,
            surface = NothingCard,
            onSurface = Color.White,
            surfaceVariant = NothingCardElevated,
            onSurfaceVariant = NothingMuted,
            outline = NothingBorder,
            error = NothingRed,
            onError = Color.White,
        )
        ThemeMode.CHARCOAL -> darkColorScheme(
            primary = Color.White,
            onPrimary = PureBlack,
            secondary = RainBlue,
            onSecondary = Color.White,
            background = CharcoalSurface,
            onBackground = TextPrimary,
            surface = Color(0xFF16161B),
            onSurface = TextPrimary,
            surfaceVariant = GlassBg,
            onSurfaceVariant = TextSecondary,
            outline = GlassBorder,
            error = RainRed,
            onError = Color.White,
        )
        ThemeMode.OLED -> darkColorScheme(
            primary = Color.White,
            onPrimary = PureBlack,
            secondary = RainBlue,
            onSecondary = Color.White,
            background = PureBlack,
            onBackground = TextPrimary,
            surface = Color(0xFF0A0A0D),
            onSurface = TextPrimary,
            surfaceVariant = GlassBg,
            onSurfaceVariant = TextSecondary,
            outline = GlassBorder,
            error = RainRed,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(
        LocalRainThemeMode provides resolvedMode,
        LocalIsNothingTheme provides isNothing,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = RainTypography,
            content = content,
        )
    }
}
