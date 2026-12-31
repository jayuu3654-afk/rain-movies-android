package com.rainmovies.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Echo Music OLED + Apple TV+ color tokens
val RainBlue = Color(0xFF2997FF)
val RainEmerald = Color(0xFF34D399)
val RainAmber = Color(0xFFFBBF24)
val RainRed = Color(0xFFEF4444)
val PureBlack = Color(0xFF000000)
val CharcoalSurface = Color(0xFF0E0E12)
val GlassBg = Color(0xFF17171C)
val GlassBorder = Color(0x1FFFFFFF)
val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFF9A9AA3)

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
    content: @Composable () -> Unit,
) {
    val bg = if (pureBlackOled) PureBlack else CharcoalSurface
    val colors = darkColorScheme(
        primary = Color.White,
        onPrimary = PureBlack,
        secondary = RainBlue,
        onSecondary = Color.White,
        background = bg,
        onBackground = TextPrimary,
        surface = if (pureBlackOled) Color(0xFF0A0A0D) else Color(0xFF16161B),
        onSurface = TextPrimary,
        surfaceVariant = GlassBg,
        onSurfaceVariant = TextSecondary,
        outline = GlassBorder,
    )

    MaterialTheme(
        colorScheme = colors,
        typography = RainTypography,
        content = content,
    )
}
