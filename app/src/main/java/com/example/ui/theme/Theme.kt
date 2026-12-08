package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

/**
 * The colour schemes are built per-composition from the user's accent
 * (1.5.1): [accent] becomes the Material primary in both schemes, with
 * the container tones derived by blending toward black/white so any
 * chosen colour — preset or fully custom — keeps readable containers.
 * The default accent is sky blue (#38BDF8) since the 1.8.0 colour
 * correction (Md reversed the brief Netflix-red default the same
 * day, 2026-12-07, in favour of sky blue + white; the 1.6.0 electric
 * violet and the red both remain Settings presets) on charcoal
 * neutrals; the derivation logic is unchanged from 1.5.1.
 */
private fun anifamDarkColorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = if (accent.luminance() > 0.55f) Color.Black else Color.White,
    primaryContainer = lerp(accent, Color.Black, 0.72f),
    onPrimaryContainer = lerp(accent, Color.White, 0.83f),
    secondary = accent.copy(alpha = 0.85f),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = AnifamRose,
    onTertiary = Color(0xFFFFFFFF),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceElevated,
    error = Color(0xFFFF6B81),
    onError = Color(0xFF2B0007)
)

private fun anifamLightColorScheme(accent: Color): androidx.compose.material3.ColorScheme {
    // Slightly deepened on light backgrounds so bright accents (amber,
    // cyan) keep enough contrast for white content.
    val primary = lerp(accent, Color.Black, 0.18f)
    return lightColorScheme(
        primary = primary,
        onPrimary = if (primary.luminance() > 0.55f) Color.Black else Color.White,
        primaryContainer = lerp(accent, Color.White, 0.80f),
        onPrimaryContainer = lerp(accent, Color.Black, 0.78f),
        secondary = LightVioletSecondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEDE2FF),
        onSecondaryContainer = Color(0xFF24005A),
        tertiary = AnifamRose,
        onTertiary = Color.White,
        background = LightBackground,
        onBackground = LightTextPrimary,
        surface = LightSurface,
        onSurface = LightTextPrimary,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightTextSecondary,
        surfaceContainerLow = LightSurface,
        surfaceContainer = LightSurfaceVariant,
        surfaceContainerHigh = LightSurfaceElevated,
        outline = LightOutline,
        outlineVariant = Color(0xFFE3E3E8),
        error = Color(0xFFBA1A1A),
        onError = Color.White
    )
}

val AnifamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AnifamTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: Color = KairoxAccentDefault,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) {
        anifamDarkColorScheme(accentColor)
    } else {
        anifamLightColorScheme(accentColor)
    }

    // Keep the global accent state in sync so the many direct KairoxAccent
    // call sites (progress bars, badges, player seekbar, selected pills)
    // follow the same chosen colour as the Material scheme — live, with
    // no restart.
    SideEffect {
        AppAccentState.current = accentColor
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AnifamTypography,
        shapes = AnifamShapes,
        content = content
    )
}
