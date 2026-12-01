package com.example

import android.os.Bundle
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

class MainActivity : ComponentActivity() {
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

            AnifamTheme(themeMode = prefs.themeMode) {
                AnifamRootApp(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    preferencesDataStore = prefsDataStore
                )
            }
        }
    }
}
