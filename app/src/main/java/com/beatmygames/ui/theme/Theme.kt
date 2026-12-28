package com.beatmygames.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beatmygames.data.GameStatus
import java.io.File

data class ShelfPalette(
    val id: String,
    val dark: Boolean,
    val ink: Color,
    val inkRaised: Color,
    val blade: Color,
    val panel: Color,
    val parchment: Color,
    val mist: Color,
    val gold: Color,
    val xbox: Color,
    val aero: Color,
    val teal: Color,
    val paused: Color,
    val danger: Color,
    val gloss: Color,
    val line: Color,
    val dashTop: Color,
    val dashMid: Color,
    val dashBottom: Color,
    val bladeTop: Color,
    val bladeBottom: Color,
    val accentTop: Color,
    val accentBottom: Color,
    val glow: Color,
    val onAccent: Color
)

data class ThemeFamily(
    val id: String,
    val dark: ShelfPalette,
    val light: ShelfPalette
)

object ThemeCatalog {
    val families = listOf(
        family(
            id = "xbox",
            accent = Color(0xFF8BE04A),
            aero = Color(0xFF4FD2E8),
            paused = Color(0xFF7EC8FF),
            darkInk = Color(0xFF06141C),
            darkRaised = Color(0xFF0E2430),
            darkBlade = Color(0xFF123444),
            lightInk = Color(0xFFE7F4F8),
            lightRaised = Color(0xFFF7FCFE),
            lightBlade = Color(0xFFD5EAF1)
        ),
        family(
            id = "aero",
            accent = Color(0xFF3DDC97),
            aero = Color(0xFF4FC3F7),
            paused = Color(0xFF81D4FA),
            darkInk = Color(0xFF06202A),
            darkRaised = Color(0xFF0C3340),
            darkBlade = Color(0xFF134656),
            lightInk = Color(0xFFE8F8FF),
            lightRaised = Color(0xFFF8FDFF),
            lightBlade = Color(0xFFD3F0FA)
        ),
        family(
            id = "threeds",
            accent = Color(0xFF00A2E8),
            aero = Color(0xFF5AD2FF),
            paused = Color(0xFF7FDBFF),
            darkInk = Color(0xFF071820),
            darkRaised = Color(0xFF102430),
            darkBlade = Color(0xFF173444),
            lightInk = Color(0xFFF2F7FB),
            lightRaised = Color(0xFFFFFFFF),
            lightBlade = Color(0xFFDCEAF3)
        ),
        family(
            id = "oled",
            accent = Color(0xFFE8E8E8),
            aero = Color(0xFFB0B0B0),
            paused = Color(0xFF9AD0FF),
            darkInk = Color(0xFF000000),
            darkRaised = Color(0xFF121212),
            darkBlade = Color(0xFF1C1C1C),
            lightInk = Color(0xFFF4F4F4),
            lightRaised = Color(0xFFFFFFFF),
            lightBlade = Color(0xFFE6E6E6)
        ),
        family(
            id = "gameboy",
            accent = Color(0xFF8BAC0F),
            aero = Color(0xFF9BBC0F),
            paused = Color(0xFF306230),
            darkInk = Color(0xFF0F1F0F),
            darkRaised = Color(0xFF1A331A),
            darkBlade = Color(0xFF244824),
            lightInk = Color(0xFFE6F0C8),
            lightRaised = Color(0xFFF4F8DC),
            lightBlade = Color(0xFFD2E09A)
        ),
        family(
            id = "playstation",
            accent = Color(0xFF4C6FFF),
            aero = Color(0xFF7AA2FF),
            paused = Color(0xFF90CAF9),
            darkInk = Color(0xFF070B18),
            darkRaised = Color(0xFF10182C),
            darkBlade = Color(0xFF182444),
            lightInk = Color(0xFFEEF2FF),
            lightRaised = Color(0xFFF8F9FF),
            lightBlade = Color(0xFFD9E1FF)
        ),
        family(
            id = "crimson",
            accent = Color(0xFFFF5A5A),
            aero = Color(0xFFFF8A73),
            paused = Color(0xFFFFB4A8),
            darkInk = Color(0xFF1A0A0C),
            darkRaised = Color(0xFF2A1216),
            darkBlade = Color(0xFF3A1A20),
            lightInk = Color(0xFFFFF1F0),
            lightRaised = Color(0xFFFFF8F7),
            lightBlade = Color(0xFFF6D9D6)
        ),
        family(
            id = "gold",
            accent = Color(0xFFE0B84A),
            aero = Color(0xFFF0D48A),
            paused = Color(0xFFFFE0A3),
            darkInk = Color(0xFF14110A),
            darkRaised = Color(0xFF221C10),
            darkBlade = Color(0xFF322816),
            lightInk = Color(0xFFFFF8E8),
            lightRaised = Color(0xFFFFFCF4),
            lightBlade = Color(0xFFF3E6C4)
        )
    )

    fun family(id: String): ThemeFamily = families.firstOrNull { it.id == id } ?: families.first()

    fun palette(id: String, dark: Boolean): ShelfPalette {
        val family = family(id)
        return if (dark) family.dark else family.light
    }
}

private fun family(
    id: String,
    accent: Color,
    aero: Color,
    paused: Color,
    darkInk: Color,
    darkRaised: Color,
    darkBlade: Color,
    lightInk: Color,
    lightRaised: Color,
    lightBlade: Color
) = ThemeFamily(
    id = id,
    dark = ShelfPalette(
        id = id,
        dark = true,
        ink = darkInk,
        inkRaised = darkRaised,
        blade = darkBlade,
        panel = darkBlade.copy(alpha = 0.72f),
        parchment = Color(0xFFF3FBFF),
        mist = Color(0xFF9BB8C4),
        gold = accent,
        xbox = accent,
        aero = aero,
        teal = aero,
        paused = paused,
        danger = Color(0xFFFF8A73),
        gloss = Color(0x66FFFFFF),
        line = aero.copy(alpha = 0.28f),
        dashTop = darkRaised,
        dashMid = darkInk,
        dashBottom = darkInk,
        bladeTop = darkBlade,
        bladeBottom = darkRaised,
        accentTop = accent.copy(alpha = 0.95f),
        accentBottom = accent,
        glow = aero.copy(alpha = 0.33f),
        onAccent = contrastOn(accent)
    ),
    light = ShelfPalette(
        id = id,
        dark = false,
        ink = lightInk,
        inkRaised = lightRaised,
        blade = lightBlade,
        panel = lightRaised.copy(alpha = 0.88f),
        parchment = Color(0xFF102028),
        mist = Color(0xFF4E6A76),
        gold = accent,
        xbox = accent,
        aero = aero,
        teal = aero,
        paused = paused,
        danger = Color(0xFFC4473A),
        gloss = Color(0x66FFFFFF),
        line = accent.copy(alpha = 0.35f),
        dashTop = lightRaised,
        dashMid = lightInk,
        dashBottom = lightBlade,
        bladeTop = lightRaised,
        bladeBottom = lightBlade,
        accentTop = accent.copy(alpha = 0.92f),
        accentBottom = accent,
        glow = aero.copy(alpha = 0.28f),
        onAccent = contrastOn(accent)
    )
)

private fun contrastOn(color: Color): Color {
    val luminance = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return if (luminance > 0.55f) Color(0xFF102028) else Color.White
}

val LocalShelfPalette = staticCompositionLocalOf { ThemeCatalog.palette("xbox", dark = true) }
val LocalAppBackground = staticCompositionLocalOf<File?> { null }

object ShelfColors {
    val ink: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.ink
    val inkRaised: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.inkRaised
    val blade: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.blade
    val panel: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.panel
    val parchment: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.parchment
    val mist: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.mist
    val gold: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.gold
    val xbox: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.xbox
    val aero: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.aero
    val teal: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.teal
    val paused: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.paused
    val danger: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.danger
    val gloss: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.gloss
    val line: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.line
    val onAccent: Color @Composable @ReadOnlyComposable get() = LocalShelfPalette.current.onAccent
}

@Composable
@ReadOnlyComposable
fun statusColor(status: GameStatus): Color = when (status) {
    GameStatus.PLAYING -> ShelfColors.xbox
    GameStatus.PAUSED -> ShelfColors.paused
    GameStatus.BACKLOG -> ShelfColors.aero
    GameStatus.BEATEN -> ShelfColors.parchment
}

@Composable
@ReadOnlyComposable
fun dashboardBrush(): Brush {
    val palette = LocalShelfPalette.current
    return Brush.verticalGradient(listOf(palette.dashTop, palette.dashMid, palette.dashBottom))
}

@Composable
@ReadOnlyComposable
fun bladeBrush(): Brush {
    val palette = LocalShelfPalette.current
    return Brush.verticalGradient(listOf(palette.bladeTop, palette.bladeBottom))
}

@Composable
@ReadOnlyComposable
fun accentBrush(): Brush {
    val palette = LocalShelfPalette.current
    return Brush.verticalGradient(listOf(palette.accentTop, palette.accentBottom))
}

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
fun BeatMyGamesTheme(
    palette: ShelfPalette,
    background: File?,
    content: @Composable () -> Unit
) {
    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = palette.xbox,
            onPrimary = palette.onAccent,
            primaryContainer = palette.blade,
            onPrimaryContainer = palette.parchment,
            secondary = palette.aero,
            onSecondary = palette.ink,
            background = palette.ink,
            onBackground = palette.parchment,
            surface = palette.ink,
            onSurface = palette.parchment,
            surfaceVariant = palette.blade,
            onSurfaceVariant = palette.mist,
            outline = palette.line,
            error = palette.danger,
            onError = Color(0xFF2A1210)
        )
    } else {
        lightColorScheme(
            primary = palette.xbox,
            onPrimary = Color.White,
            primaryContainer = palette.blade,
            onPrimaryContainer = palette.parchment,
            secondary = palette.aero,
            onSecondary = palette.parchment,
            background = palette.ink,
            onBackground = palette.parchment,
            surface = palette.inkRaised,
            onSurface = palette.parchment,
            surfaceVariant = palette.blade,
            onSurfaceVariant = palette.mist,
            outline = palette.line,
            error = palette.danger,
            onError = Color.White
        )
    }
    CompositionLocalProvider(
        LocalShelfPalette provides palette,
        LocalAppBackground provides background
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
