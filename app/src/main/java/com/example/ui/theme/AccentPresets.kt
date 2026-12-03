package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Accent colour presets offered in Settings → Appearance (1.5.1). The
 * first entry is the default Netflix red; picking any preset (or a fully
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

val ACCENT_PRESETS: List<AccentPreset> = listOf(
    AccentPreset("Netflix Red", KairoxRedDefault),
    AccentPreset("Crimson", Color(0xFFFF1744)),
    AccentPreset("Violet", AnifamViolet),
    AccentPreset("Blue", Color(0xFF2196F3)),
    AccentPreset("Cyan", Color(0xFF00B8D4)),
    AccentPreset("Emerald", AnifamEmerald),
    AccentPreset("Amber", Color(0xFFFFB300)),
    AccentPreset("Orange", Color(0xFFFF7A00)),
    AccentPreset("Rose", AnifamRose)
)
