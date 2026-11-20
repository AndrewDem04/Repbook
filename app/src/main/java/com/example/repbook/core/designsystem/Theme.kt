package com.example.repbook.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.repbook.R
import com.example.repbook.core.data.ThemeSetting

/*
 * Colors and fonts from docs/DESIGN.md. Dynamic (wallpaper) color is off on purpose:
 * day colors carry meaning and must look the same everywhere.
 */

/** Colors that Material doesn't have a slot for. Read them with `RepbookTheme.colors`. */
@Immutable
data class RepbookColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val chip: Color,
    val accent: Color,
    val ok: Color,
    val danger: Color,
    val isDark: Boolean,
)

private val LightColors = RepbookColors(
    background = Color(0xFFF3F2EE),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF1D1C21),
    muted = Color(0xFF6F6D78),
    line = Color(0xFFE7E5DF),
    chip = Color(0xFFEFEEE9),
    accent = Color(0xFFFF6B4A),
    ok = Color(0xFF1FB877),
    danger = Color(0xFFE2532F),
    isDark = false,
)

private val DarkColors = LightColors.copy(
    background = Color(0xFF131317),
    card = Color(0xFF1D1D23),
    text = Color(0xFFECECF1),
    muted = Color(0xFF9B99A7),
    line = Color(0xFF2B2B34),
    chip = Color(0xFF27272F),
    isDark = true,
)

private val LocalRepbookColors = staticCompositionLocalOf { LightColors }

/** "#ff6b4a" → Color. Falls back to the accent color for anything unreadable. */
fun hexColor(hex: String): Color =
    runCatching { Color(hex.toColorInt()) }.getOrDefault(LightColors.accent)

// ---- Fonts (bundled, both support Greek) ----

private fun manrope(weight: Int) = Font(
    R.font.manrope,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private fun mono(weight: Int) = Font(
    R.font.jetbrains_mono,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Manrope = FontFamily(manrope(500), manrope(600), manrope(700), manrope(800))
val JetBrainsMono = FontFamily(mono(500), mono(600), mono(700))

/** Text styles used across the app. Read them with `RepbookTheme.type`. */
object RepbookType {
    val screenTitle = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, letterSpacing = (-0.02).em, lineHeight = 36.sp)
    val bandTitle = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp)
    val cardTitle = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, lineHeight = 21.sp)
    val exerciseTitle = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp)
    val body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp)
    val bodyBold = body.copy(fontWeight = FontWeight.Bold)
    val secondary = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    val button = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    val eyebrow = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.16.em)
    val number = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    val numberSmall = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    val input = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    val clock = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 22.sp)
}

object RepbookTheme {
    val colors: RepbookColors
        @Composable @ReadOnlyComposable
        get() = LocalRepbookColors.current
    val type = RepbookType
}

/** Whether this theme setting means dark mode right now. */
@Composable
fun ThemeSetting.isDark(): Boolean = when (this) {
    ThemeSetting.SYSTEM -> isSystemInDarkTheme()
    ThemeSetting.LIGHT -> false
    ThemeSetting.DARK -> true
}

@Composable
fun RepbookTheme(
    theme: ThemeSetting = ThemeSetting.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = theme.isDark()
    val colors = if (dark) DarkColors else LightColors
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val colorScheme = base.copy(
        primary = colors.accent,
        onPrimary = Color.White,
        background = colors.background,
        onBackground = colors.text,
        surface = colors.card,
        onSurface = colors.text,
        surfaceContainer = colors.card,
        surfaceContainerHigh = colors.card,
        onSurfaceVariant = colors.muted,
        outline = colors.line,
        outlineVariant = colors.line,
        secondaryContainer = colors.chip,
        error = colors.danger,
    )
    val typography = Typography().run {
        copy(
            bodyLarge = RepbookType.body,
            bodyMedium = RepbookType.body,
            bodySmall = RepbookType.secondary,
            labelLarge = RepbookType.button,
            labelMedium = RepbookType.label,
            labelSmall = RepbookType.label,
            titleLarge = RepbookType.cardTitle.copy(fontSize = 20.sp),
            titleMedium = RepbookType.cardTitle,
        )
    }
    CompositionLocalProvider(LocalRepbookColors provides colors) {
        MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
    }
}
