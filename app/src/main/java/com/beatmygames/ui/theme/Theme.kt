package com.beatmygames.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatmygames.data.GameStatus

object ShelfColors {
    val ink = Color(0xFF06141C)
    val inkRaised = Color(0xFF0E2430)
    val blade = Color(0xFF123444)
    val panel = Color(0xCC143848)
    val parchment = Color(0xFFF3FBFF)
    val mist = Color(0xFF9BB8C4)
    val gold = Color(0xFF8BE04A)
    val xbox = Color(0xFF8BE04A)
    val aero = Color(0xFF4FD2E8)
    val teal = Color(0xFF4FD2E8)
    val paused = Color(0xFF7EC8FF)
    val danger = Color(0xFFFF8A73)
    val gloss = Color(0x66FFFFFF)
    val line = Color(0x334FD2E8)
}

fun statusColor(status: GameStatus): Color = when (status) {
    GameStatus.PLAYING -> ShelfColors.xbox
    GameStatus.PAUSED -> ShelfColors.paused
    GameStatus.BACKLOG -> ShelfColors.aero
    GameStatus.BEATEN -> ShelfColors.parchment
}

fun dashboardBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0B2A38),
        Color(0xFF071820),
        Color(0xFF051016)
    )
)

fun bladeBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A4A5C),
        Color(0xFF0E2C3A)
    )
)

fun accentBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFB6F56A),
        Color(0xFF6FCB2E)
    )
)

private val DarkScheme = darkColorScheme(
    primary = ShelfColors.xbox,
    onPrimary = Color(0xFF102008),
    primaryContainer = Color(0xFF1E3A18),
    onPrimaryContainer = ShelfColors.parchment,
    secondary = ShelfColors.aero,
    onSecondary = Color(0xFF042028),
    secondaryContainer = Color(0xFF163844),
    onSecondaryContainer = Color(0xFFD7F6FF),
    background = ShelfColors.ink,
    onBackground = ShelfColors.parchment,
    surface = ShelfColors.ink,
    onSurface = ShelfColors.parchment,
    surfaceVariant = ShelfColors.blade,
    onSurfaceVariant = ShelfColors.mist,
    surfaceContainerLowest = Color(0xFF040E14),
    surfaceContainerLow = Color(0xFF0A1C26),
    surfaceContainer = ShelfColors.inkRaised,
    surfaceContainerHigh = Color(0xFF163444),
    surfaceContainerHighest = Color(0xFF1C4050),
    outline = Color(0xFF3D6A7A),
    error = ShelfColors.danger,
    onError = Color(0xFF2A1210)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun BeatMyGamesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
