package com.grittech.pathfit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Every colour the UI uses, so the whole app can switch between dark and light. */
@Immutable
class FitPalette(
    val isDark: Boolean,
    val canvas: Color,
    val canvasDeep: Color,
    val cardRest: Color,
    val cardHigh: Color,
    val cardHighest: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkDim: Color,
    val line: Color,
    val mint: Color,
    val mintDeep: Color,
    val onMint: Color,
    val cyan: Color,
    val amber: Color,
    val danger: Color,
    val selectedTint: Color,
)

val DarkPalette = FitPalette(
    isDark = true,
    canvas = Color(0xFF0E1321),
    canvasDeep = Color(0xFF090E1C),
    cardRest = Color(0xFF161B2A),
    cardHigh = Color(0xFF1A1F2E),
    cardHighest = Color(0xFF252A39),
    ink = Color(0xFFDEE2F6),
    inkMuted = Color(0xFFBACBBE),
    inkDim = Color(0xFF849589),
    line = Color(0xFF1A243B),
    mint = Color(0xFF6DFFBA),
    mintDeep = Color(0xFF00E599),
    onMint = Color(0xFF003822),
    cyan = Color(0xFF7BD0FF),
    amber = Color(0xFFFFBC68),
    danger = Color(0xFFFFB4AB),
    selectedTint = Color(0xFF10261C),
)

/** Light palette: accents are darkened so text and icons keep WCAG-level contrast on white. */
val LightPalette = FitPalette(
    isDark = false,
    canvas = Color(0xFFF5F7FB),
    canvasDeep = Color(0xFFFFFFFF),
    cardRest = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFEFF2F8),
    cardHighest = Color(0xFFE3E8F1),
    ink = Color(0xFF0F172A),
    inkMuted = Color(0xFF475467),
    inkDim = Color(0xFF667085),
    line = Color(0xFFD9E0EA),
    mint = Color(0xFF00805A),
    mintDeep = Color(0xFF00A472),
    onMint = Color(0xFFFFFFFF),
    cyan = Color(0xFF0B6FA4),
    amber = Color(0xFF9A5B00),
    danger = Color(0xFFB3261E),
    selectedTint = Color(0xFFE2F5EC),
)

/**
 * The active palette lives in snapshot state, so the colour tokens below can be read from any
 * code (composable or not) and every reader recomposes or redraws when the theme changes.
 */
object ThemeState {
    var palette: FitPalette by mutableStateOf(DarkPalette)
}

val Canvas: Color get() = ThemeState.palette.canvas
val CanvasDeep: Color get() = ThemeState.palette.canvasDeep
val CardRest: Color get() = ThemeState.palette.cardRest
val CardHigh: Color get() = ThemeState.palette.cardHigh
val CardHighest: Color get() = ThemeState.palette.cardHighest
val Ink: Color get() = ThemeState.palette.ink
val InkMuted: Color get() = ThemeState.palette.inkMuted
val InkDim: Color get() = ThemeState.palette.inkDim
val Line: Color get() = ThemeState.palette.line
val Mint: Color get() = ThemeState.palette.mint
val MintDeep: Color get() = ThemeState.palette.mintDeep
val OnMint: Color get() = ThemeState.palette.onMint
val Cyan: Color get() = ThemeState.palette.cyan
val Amber: Color get() = ThemeState.palette.amber
val Danger: Color get() = ThemeState.palette.danger
val SelectedTintColor: Color get() = ThemeState.palette.selectedTint

private fun schemeFor(p: FitPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.mint,
        onPrimary = p.onMint,
        primaryContainer = p.mintDeep,
        onPrimaryContainer = Color(0xFF00613E),
        secondary = p.cyan,
        onSecondary = Color(0xFF00354A),
        tertiary = p.amber,
        background = p.canvas,
        onBackground = p.ink,
        surface = p.canvas,
        onSurface = p.ink,
        surfaceVariant = p.cardHighest,
        onSurfaceVariant = p.inkMuted,
        outline = p.inkDim,
        error = p.danger,
    )
} else {
    lightColorScheme(
        primary = p.mint,
        onPrimary = p.onMint,
        primaryContainer = p.selectedTint,
        onPrimaryContainer = p.mint,
        secondary = p.cyan,
        onSecondary = Color.White,
        tertiary = p.amber,
        background = p.canvas,
        onBackground = p.ink,
        surface = p.cardRest,
        onSurface = p.ink,
        surfaceVariant = p.cardHighest,
        onSurfaceVariant = p.inkMuted,
        outline = p.inkDim,
        error = p.danger,
    )
}

private val type = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp),
)

/** [mode] is "system", "light" or "dark". Returns whether dark colours are active. */
@Composable
fun resolveDark(mode: String): Boolean = when (mode) {
    "light" -> false
    "dark" -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun FitPathTheme(mode: String = "dark", content: @Composable () -> Unit) {
    val palette = if (resolveDark(mode)) DarkPalette else LightPalette
    if (ThemeState.palette !== palette) ThemeState.palette = palette
    MaterialTheme(colorScheme = schemeFor(palette), typography = type, content = content)
}
