package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// KaiRox Brand Accents — electric-violet design system (1.6.0).
//
// The 1.6.0 theme replacement retired the Netflix-red system wholesale:
// the app accent is now an elegant electric violet on deep charcoal
// neutrals. The accent remains user-customizable (Settings → Appearance →
// Accent colour, since 1.5.1): [KairoxAccent] reads the live accent from
// [AppAccentState], so every existing call site follows the chosen colour
// immediately — buttons, selected pills/chips/tabs, progress bars, badges
// and player accents — with no restart and no animation cost (a plain
// snapshot-state read). [KairoxAccentDefault] is the fixed electric
// violet: it is the fallback when the user has never picked an accent,
// and it pins surfaces that must NOT follow the app accent (the profile
// accentKey presets in ProfileAccents.kt).
val KairoxViolet = Color(0xFF8B5CF6)
val KairoxVioletDeep = Color(0xFF7C3AED)

/** Sky blue — the app-wide default accent since 1.8.0's colour
 *  correction (Md, 2026-12-07 evening): the Netflix-red identity was
 *  reversed the same day it shipped in code, in favour of আকাশি
 *  (sky blue) + white. #38BDF8 is a bright, clean sky that stays
 *  luminous on the app's dark charcoal surfaces and matches AniFam's
 *  light feel; white remains the foreground/outline colour on and
 *  around it. Users who picked another accent in Settings keep
 *  theirs; this is only the fallback for "never chosen". */
val KairoxSky = Color(0xFF38BDF8)

/** Netflix red — KaiRox's 1.5.x brand colour and, briefly, the 1.8.0
 *  default; Md reversed it the same day (2026-12-07) in favour of
 *  [KairoxSky]. Kept only as a Settings preset for anyone who wants
 *  it; it is no longer the identity colour anywhere. */
val KairoxRed = Color(0xFFE50914)

val KairoxAccentDefault = KairoxViolet

object AppAccentState {
    var current: Color by mutableStateOf(KairoxAccentDefault)
}

val KairoxAccent: Color
    get() = AppAccentState.current

val KairoxAccentDim: Color
    get() = lerp(AppAccentState.current, Color.Black, 0.22f)

/** Resolves a persisted accent ARGB (0 = never chosen) to a [Color].
 *  "Never chosen" resolves to sky blue ([KairoxSky]) since the 1.8.0
 *  colour correction (2026-12-07). */
fun accentColorFromArgb(argb: Long): Color =
    if (argb == 0L) KairoxSky else Color(argb.toInt())

val AnifamViolet = KairoxViolet
val AnifamVioletDeep = KairoxVioletDeep
val AnifamRose = Color(0xFFFF4D8D)
val AnifamAmber = Color(0xFFFACC15)
val AnifamEmerald = Color(0xFF22C55E)

// Dark Theme Surface Hierarchy (charcoal neutrals)
val DarkBackground = Color(0xFF0B0B0E)
val DarkSurface = Color(0xFF15151B)
val DarkSurfaceVariant = Color(0xFF1C1C24)
val DarkSurfaceElevated = Color(0xFF23232D)
val DarkOutline = Color(0xFF2C2C38)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFB3B3B3)

// Light Theme Surface Hierarchy (kept for the system light scheme)
val LightBackground = Color(0xFFF8F8FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEEFF3)
val LightSurfaceElevated = Color(0xFFE2E2EA)
val LightOutline = Color(0xFFC7C7D1)
val LightVioletPrimary = Color(0xFF6D28D9)
val LightVioletSecondary = Color(0xFF6428D4)
val LightTextPrimary = Color(0xFF131318)
val LightTextSecondary = Color(0xFF55555F)
