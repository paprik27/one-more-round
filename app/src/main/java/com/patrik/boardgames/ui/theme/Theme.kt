package com.patrik.boardgames.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.isSpecified
import com.patrik.boardgames.settings.AccentChoice
import com.patrik.boardgames.settings.AppSettings
import com.patrik.boardgames.settings.BackgroundChoice
import com.patrik.boardgames.settings.FontChoice

private val FallbackAccent = Color(0xFFF0BD7A)

/** A dark scheme built around one accent colour. */
private fun accentScheme(accent: Color): ColorScheme {
    val onAccent = lerp(accent, Color.Black, 0.75f)
    val container = lerp(accent, Color.Black, 0.6f)
    val onContainer = lerp(accent, Color.White, 0.6f)
    val muted = lerp(accent, Color(0xFF9E9E9E), 0.45f)
    return darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondary = muted,
        onSecondary = lerp(muted, Color.Black, 0.75f),
        secondaryContainer = lerp(muted, Color.Black, 0.65f),
        onSecondaryContainer = lerp(muted, Color.White, 0.6f),
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = container,
        onTertiaryContainer = onContainer,
    )
}

/** Same scheme on a true black background (saves battery on OLED screens). */
private fun ColorScheme.onBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
    surfaceVariant = Color(0xFF1C1C1C),
)

private fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.Standard -> FontFamily.Default
    FontChoice.Serif -> FontFamily.Serif
    FontChoice.Typewriter -> FontFamily.Monospace
    FontChoice.Handwritten -> FontFamily.Cursive
}

private fun TextStyle.adjust(family: FontFamily, scale: Float): TextStyle = copy(
    fontFamily = family,
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

private fun typographyFor(settings: AppSettings): Typography {
    val f = settings.font.family()
    val s = settings.textSize.scale
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.adjust(f, s), displayMedium = t.displayMedium.adjust(f, s),
        displaySmall = t.displaySmall.adjust(f, s), headlineLarge = t.headlineLarge.adjust(f, s),
        headlineMedium = t.headlineMedium.adjust(f, s), headlineSmall = t.headlineSmall.adjust(f, s),
        titleLarge = t.titleLarge.adjust(f, s), titleMedium = t.titleMedium.adjust(f, s),
        titleSmall = t.titleSmall.adjust(f, s), bodyLarge = t.bodyLarge.adjust(f, s),
        bodyMedium = t.bodyMedium.adjust(f, s), bodySmall = t.bodySmall.adjust(f, s),
        labelLarge = t.labelLarge.adjust(f, s), labelMedium = t.labelMedium.adjust(f, s),
        labelSmall = t.labelSmall.adjust(f, s),
    )
}

/** The app is always in night mode, whatever the phone's own setting. Font and colours come from Settings. */
@Composable
fun BoardGamesTheme(settings: AppSettings = AppSettings(), content: @Composable () -> Unit) {
    val base = when {
        settings.accent == AccentChoice.Phone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicDarkColorScheme(LocalContext.current)
        else -> accentScheme(settings.accent.argb?.let { Color(it) } ?: FallbackAccent)
    }
    val scheme = if (settings.background == BackgroundChoice.Black) base.onBlack() else base
    MaterialTheme(colorScheme = scheme, typography = typographyFor(settings), content = content)
}
