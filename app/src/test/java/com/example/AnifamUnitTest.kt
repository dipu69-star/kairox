package com.example

import com.example.data.model.Episode
import com.example.data.model.ThemeMode
import com.example.data.model.VideoAsset
import com.example.data.model.WatchlistStatus
import com.example.ui.components.formatDurationMs
import org.junit.Assert.assertEquals
import org.junit.Test

class AnifamUnitTest {

    @Test
    fun themeMode_deserializesSafelyWithDefaultDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromSerialized("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromSerialized("LIGHT"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromSerialized("system"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromSerialized("unknown_value"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromSerialized(null))
    }

    @Test
    fun watchlistStatus_deserializesSafelyWithDefaultPlanToWatch() {
        assertEquals(WatchlistStatus.WATCHING, WatchlistStatus.fromSerialized("watching"))
        assertEquals(WatchlistStatus.COMPLETED, WatchlistStatus.fromSerialized("completed"))
        assertEquals(WatchlistStatus.PLAN_TO_WATCH, WatchlistStatus.fromSerialized("invalid"))
        assertEquals(WatchlistStatus.PLAN_TO_WATCH, WatchlistStatus.fromSerialized(null))
    }

    @Test
    fun episode_bestStreamUrl_prefersHlsOverVideoUrl() {
        val hlsEp = Episode(hlsUrl = "https://cdn.example.com/ep1.m3u8", videoUrl = "https://cdn.example.com/ep1.mp4")
        assertEquals("https://cdn.example.com/ep1.m3u8", hlsEp.bestStreamUrl)

        val fallbackEp = Episode(hlsUrl = "", videoUrl = "https://cdn.example.com/ep1.mp4")
        assertEquals("https://cdn.example.com/ep1.mp4", fallbackEp.bestStreamUrl)
    }

    @Test
    fun videoAsset_bestUrl_prefersHlsOverStreamUrl() {
        val asset = VideoAsset(hlsUrl = "https://cdn.example.com/1080p.m3u8", streamUrl = "https://cdn.example.com/1080p.mp4")
        assertEquals("https://cdn.example.com/1080p.m3u8", asset.bestUrl)
    }

    @Test
    fun formatDurationMs_formatsMinutesAndHours() {
        assertEquals("00:00", formatDurationMs(0L))
        assertEquals("02:05", formatDurationMs(125_000L))
        assertEquals("1:01:05", formatDurationMs(3_665_000L))
    }
}
