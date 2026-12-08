package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Accent colour presets offered in Settings → Appearance (1.5.1). The
 * first entry is the default: sky blue, KaiRox's identity colour
 * since the 1.8.0 colour correction (Md reversed the brief Netflix-
 * red default the same day, 2026-12-07, in favour of আকাশি + white;
 * the red and the 1.6.0 electric violet remain available here as
 * presets). Picking any preset (or a fully
 * custom colour from the picker) stores its ARGB in the local
 * preferences DataStore and drives the app-wide accent via
 * [AppAccentState] / the Material colour scheme primary. These presets
 * are independent of the profile accentKey presets (ProfileAccents.kt),
 * which decorate the profile screen only.
 */
data class AccentPreset(
    val label: String,
    val color: Color
)

/** 1.9.0: preset list replaced with the AnimeX theme's own accent
 *  presets (Sky Blue first — the theme identity). Custom colours from
 *  the picker still work exactly as before. */
val ACCENT_PRESETS: List<AccentPreset> = listOf(
    AccentPreset("Sky Blue", KairoxSky),
    AccentPreset("White Ice", Color(0xFFE0F2FE)),
    AccentPreset("Violet", KairoxViolet),
    AccentPreset("Emerald", Color(0xFF34D399)),
    AccentPreset("Amber", Color(0xFFFBBF24)),
    AccentPreset("Pink", Color(0xFFF472B6))
)
