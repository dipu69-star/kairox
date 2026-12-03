package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Preset profile accents (1.4.2). The chosen key is stored on the user doc
 * as users/{uid}.accentKey and drives the profile banner gradient (when no
 * bannerUrl image is set), the initial-letter avatar tint and the profile
 * header accents. This is per-user profile decoration only. The first
 * preset keeps its stored key "cyan" for backward compatibility with
 * existing user docs, but since the 1.6.0 theme replacement it renders as
 * the electric-violet default — it is deliberately pinned to
 * [KairoxAccentDefault] and does NOT follow the user-customizable
 * app-wide accent (Settings → Appearance → Accent colour, 1.5.1), which
 * drives the Material primary and every [KairoxAccent] call site
 * everywhere else in the app. Users who never picked a profile accent (or
 * picked the old default) get the violet preset here, while explicit
 * choices (violet / crimson / emerald / amber / rose) keep working
 * unchanged.
 */
data class ProfileAccent(
    val key: String,
    val label: String,
    val gradient: List<Color>,
    val solid: Color
)

val PROFILE_ACCENTS: List<ProfileAccent> = listOf(
    ProfileAccent(
        key = "cyan",
        label = "Electric Violet",
        gradient = listOf(KairoxAccentDefault, Color(0xFF4C1D95)),
        solid = KairoxAccentDefault
    ),
    ProfileAccent(
        key = "violet",
        label = "Violet",
        gradient = listOf(AnifamViolet, AnifamVioletDeep),
        solid = AnifamViolet
    ),
    ProfileAccent(
        key = "crimson",
        label = "Crimson",
        gradient = listOf(Color(0xFFFF1744), Color(0xFF8E0E2E)),
        solid = Color(0xFFFF1744)
    ),
    ProfileAccent(
        key = "emerald",
        label = "Emerald",
        gradient = listOf(AnifamEmerald, Color(0xFF00BFA5)),
        solid = AnifamEmerald
    ),
    ProfileAccent(
        key = "amber",
        label = "Amber",
        gradient = listOf(AnifamAmber, Color(0xFFFF8F00)),
        solid = AnifamAmber
    ),
    ProfileAccent(
        key = "rose",
        label = "Rose",
        gradient = listOf(AnifamRose, Color(0xFFC2185B)),
        solid = AnifamRose
    )
)

/** Resolves a stored accentKey to its preset; blank/unknown falls back to the violet default. */
fun profileAccent(key: String?): ProfileAccent =
    PROFILE_ACCENTS.firstOrNull { it.key == key } ?: PROFILE_ACCENTS.first()
