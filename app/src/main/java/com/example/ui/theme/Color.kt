package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// KaiRox Brand Accents — Netflix-style red design system (1.5.0).
//
// The app accent is user-customizable since 1.5.1 (Settings → Appearance →
// Accent colour). [KairoxRed] is no longer a fixed constant: it reads the
// live accent from [AppAccentState], so every existing call site follows
// the chosen colour immediately — buttons, selected pills/chips/tabs,
// progress bars, badges and player accents — with no restart and no
// animation cost (a plain snapshot-state read). [KairoxRedDefault] stays
// as the fixed Netflix red: it is the fallback when the user has never
// picked an accent, and it pins surfaces that must NOT follow the app
// accent (the profile accentKey presets in ProfileAccents.kt).
val KairoxRedDefault = Color(0xFFE50914)

object AppAccentState {
    var current: Color by mutableStateOf(KairoxRedDefault)
}

val KairoxRed: Color
    get() = AppAccentState.current

val KairoxRedDim: Color
    get() = lerp(AppAccentState.current, Color.Black, 0.22f)

/** Resolves a persisted accent ARGB (0 = never chosen) to a [Color]. */
fun accentColorFromArgb(argb: Long): Color =
    if (argb == 0L) KairoxRedDefault else Color(argb.toInt())

val AnifamViolet = Color(0xFF9D5CFF)
val AnifamVioletDeep = Color(0xFF6B2CF5)
val AnifamRose = Color(0xFFFF4D8D)
val AnifamAmber = Color(0xFFFACC15)
val AnifamEmerald = Color(0xFF22C55E)

// Dark Theme Surface Hierarchy (Netflix neutrals)
val DarkBackground = Color(0xFF0B0B0F)
val DarkSurface = Color(0xFF14141C)
val DarkSurfaceVariant = Color(0xFF1C1C26)
val DarkSurfaceElevated = Color(0xFF23232F)
val DarkOutline = Color(0xFF2E2E3C)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFB3B3B3)

// Light Theme Surface Hierarchy (kept for the system light scheme)
val LightBackground = Color(0xFFF7F7F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECECEF)
val LightSurfaceElevated = Color(0xFFDEDEE3)
val LightOutline = Color(0xFFC9C9D1)
val LightCyanPrimary = Color(0xFFB00610)
val LightVioletSecondary = Color(0xFF6428D4)
val LightTextPrimary = Color(0xFF141419)
val LightTextSecondary = Color(0xFF55555F)
