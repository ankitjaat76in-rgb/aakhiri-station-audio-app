package com.aakhiristation.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object StationColors {
    val BgTopLeft = Color(0xFF0E1E2E)
    val BgCenter = Color(0xFF101924)
    val BgBottomRight = Color(0xFF281319)

    val SurfaceCard = Color(0xFF16212E)
    val SurfaceCardElevated = Color(0xFF1B2736)
    val SurfaceGlass = Color(0xD9141F2C)
    val SurfacePill = Color(0xFF222E3D)
    val BorderSubtle = Color(0xFF2B3B4E)
    val BorderMuted = Color(0xFF223041)

    val AccentCyan = Color(0xFF69C9D0)
    val AccentCyanSoft = Color(0xFF8CD7DB)
    val AccentCoral = Color(0xFFFF7A59)
    val AccentAmber = Color(0xFFF6B93B)
    val BadgeCrimson = Color(0xFFB33939)
    val BadgeCrimsonBright = Color(0xFFD94A4A)

    val TextPrimary = Color(0xFFF4F7FB)
    val TextSecondary = Color(0xFF9FB0C4)
    val TextTertiary = Color(0xFF6E8096)

    val AccentGradient = Brush.horizontalGradient(
        colors = listOf(AccentCyan, AccentCoral)
    )

    val PlayButtonGradient = Brush.linearGradient(
        colors = listOf(AccentCyanSoft, Color(0xFFF6B18F), AccentCoral)
    )

    val BackgroundBrush = Brush.linearGradient(
        colors = listOf(BgTopLeft, BgCenter, BgBottomRight)
    )
}

private val DarkPalette = darkColorScheme(
    primary = StationColors.AccentCyan,
    secondary = StationColors.AccentCoral,
    tertiary = StationColors.AccentAmber,
    background = StationColors.BgCenter,
    surface = StationColors.SurfaceCard,
    surfaceVariant = StationColors.SurfaceCardElevated,
    onPrimary = Color(0xFF0B141E),
    onSecondary = Color.White,
    onBackground = StationColors.TextPrimary,
    onSurface = StationColors.TextPrimary,
    onSurfaceVariant = StationColors.TextSecondary,
    outline = StationColors.BorderSubtle,
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = StationColors.TextPrimary,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = StationColors.TextPrimary,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = StationColors.TextPrimary,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = StationColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = StationColors.TextSecondary,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = StationColors.TextSecondary,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = StationColors.TextPrimary,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = StationColors.TextSecondary,
    ),
)

@Composable
fun AakhiriStationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        typography = AppTypography,
        content = content,
    )
}
