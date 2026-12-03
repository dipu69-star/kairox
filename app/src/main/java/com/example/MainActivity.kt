package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LocalPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.ui.navigation.AnifamRootApp
import com.example.ui.theme.AnifamTheme
import com.example.ui.theme.accentColorFromArgb

/**
 * Set by PlayerScreen while an episode is loaded and playable, so that
 * leaving the app (Home button / recents) drops the player into
 * Picture-in-Picture instead of pausing behind the launcher.
 */
object PlayerPipSession {
    @Volatile
    var active: Boolean = false
}

class MainActivity : ComponentActivity() {

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (PlayerPipSession.active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                )
            } catch (_: Exception) {
                // PiP not available on this device; playback continues normally.
            }
        }
    }
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefsDataStore = remember { UserPreferencesDataStore(applicationContext) }
            val prefs by prefsDataStore.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = LocalPreferences()
            )
            val windowSizeClass = calculateWindowSizeClass(this)

            AnifamTheme(
                themeMode = prefs.themeMode,
                accentColor = accentColorFromArgb(prefs.accentColorArgb)
            ) {
                AnifamRootApp(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    preferencesDataStore = prefsDataStore
                )
            }
        }
    }
}
