package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.ui.components.XChip
import com.example.ui.theme.ACCENT_PRESETS
import com.example.ui.theme.KairoxAccent
import com.example.ui.theme.accentColorFromArgb
import com.example.ui.viewmodel.ProfileSettingsViewModel

/**
 * Settings + About (1.9.0, AnimeX theme): section headers in the
 * accent colour, plain switch / radio / chip rows and an accent
 * preset row, over the same [ProfileSettingsViewModel] calls as
 * before — theme mode, accent presets plus the fully custom colour
 * picker, preferred quality, preferred subtitle language and the
 * autoplay switch. The About section at the bottom is informational
 * (this screen's signature has no About navigation callback; the full
 * About page is reachable from Profile).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProfileSettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = (state as? UiState.Success)?.data?.preferences
    val currentTheme = prefs?.themeMode ?: ThemeMode.DARK
    val currentAccentArgb = prefs?.accentColorArgb ?: 0L
    val currentQuality = prefs?.preferredQuality ?: "Auto"
    val currentSub = prefs?.preferredSubtitleLang ?: "off"
    val autoPlayNext = prefs?.autoPlayNext ?: true

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Appearance
            item { SettingsHeader("Appearance") }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updateThemeMode(mode) }
                                .padding(vertical = 4.dp)
                                .testTag("settings_theme_${mode.serialized}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentTheme == mode,
                                onClick = { viewModel.updateThemeMode(mode) }
                            )
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    // Accent colour: presets + a fully custom picker.
                    // Applies live across the whole app and is stored
                    // locally (DataStore), so it survives restarts.
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Accent colour",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Used for buttons, highlights and progress bars across the app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AccentPresetRow(
                        currentArgb = currentAccentArgb,
                        onPick = { color ->
                            viewModel.updateAccentColor(color.toArgb().toLong())
                        }
                    )
                }
            }

            // Playback
            item { SettingsHeader("Playback") }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Preferred quality",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Auto", "1080p", "720p", "480p")) { q ->
                            XChip(
                                label = q,
                                active = currentQuality == q,
                                onClick = { viewModel.updatePreferredQuality(q) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Preferred subtitle language",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "off" to "Off",
                                "en" to "English",
                                "ja" to "Japanese",
                                "es" to "Spanish"
                            )
                        ) { (code, label) ->
                            XChip(
                                label = label,
                                active = currentSub == code,
                                onClick = { viewModel.updatePreferredSubtitleLang(code) }
                            )
                        }
                    }
                }
            }
            item {
                SettingsSwitchRow(
                    title = "Autoplay next episode",
                    subtitle = "Automatically start the next episode when playback ends",
                    checked = autoPlayNext,
                    onCheckedChange = viewModel::updateAutoPlayNext,
                    modifier = Modifier.testTag("settings_autoplay_switch")
                )
            }

            // About (informational — no navigation callback on this screen)
            item { SettingsHeader("About") }
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        text = "KaiRox",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Full version info, " +
                            "credits and backend details are on the About page (Profile → About KaiRox).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("configured")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "About KaiRox",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A1120), Color(0xFF0C4A6E))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_anifam_logo),
                            contentDescription = "KaiRox Logo",
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "KaiRox Native Android Edition • v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoxAccent
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AboutInfoRow("Platform", "Native Kotlin & Jetpack Compose")
                    AboutInfoRow("Streaming Engine", "AndroidX Media3 ExoPlayer (HLS)")
                    AboutInfoRow("Backend Sync", "Cloud Firestore & Firebase Auth")
                    AboutInfoRow("Database ID", dbId)
                    AboutInfoRow("Collections", "anime, genres, seasons, episodes, videoAssets, subtitles, users, watchHistory, watchlists, favorites, appSettings")
                }
            }
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = KairoxAccent)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Accent colour presets (AnimeX row style): one swatch per preset in
 * [ACCENT_PRESETS] plus a "Custom" swatch that opens
 * [AccentPickerDialog]. The selected swatch carries a bold ring and a
 * check mark.
 */
@Composable
private fun AccentPresetRow(
    currentArgb: Long,
    onPick: (Color) -> Unit
) {
    val current = accentColorFromArgb(currentArgb)
    val currentArgbInt = current.toArgb()
    val isCustomSelected = ACCENT_PRESETS.none { it.color.toArgb() == currentArgbInt }
    var showPicker by remember { mutableStateOf(false) }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(ACCENT_PRESETS) { preset ->
            AccentSwatch(
                color = preset.color,
                label = preset.label,
                selected = preset.color.toArgb() == currentArgbInt,
                onClick = { onPick(preset.color) }
            )
        }
        item {
            AccentSwatch(
                color = null,
                label = "Custom",
                selected = isCustomSelected,
                onClick = { showPicker = true }
            )
        }
    }

    if (showPicker) {
        AccentPickerDialog(
            initial = current,
            onDismiss = { showPicker = false },
            onApply = { color ->
                showPicker = false
                onPick(color)
            }
        )
    }
}

@Composable
private fun AccentSwatch(
    color: Color?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(58.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("settings_accent_${label.lowercase().replace(" ", "_")}")
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .then(
                    if (color != null) {
                        Modifier.background(color)
                    } else {
                        Modifier.background(
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFF1744), Color(0xFFFFB300),
                                    Color(0xFF22C55E), Color(0xFF2196F3),
                                    Color(0xFF9D5CFF), Color(0xFFFF1744)
                                )
                            )
                        )
                    }
                )
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (color != null && color.luminance() > 0.55f) {
                        Color.Black
                    } else {
                        Color.White
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Custom accent picker: three plain sliders (hue / saturation /
 * brightness), a live preview block and a hex field — stock Material 3
 * controls only, no new dependencies and nothing animated. Sliders and
 * the hex field stay in sync both ways; "Apply" commits the colour.
 */
@Composable
private fun AccentPickerDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit
) {
    val initialHsv = remember(initial) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) }
    }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var brightness by remember { mutableStateOf(initialHsv[2]) }
    var hexText by remember { mutableStateOf(accentHex(initial)) }
    val picked = Color.hsv(hue, saturation, brightness)

    fun syncFromHex(input: String) {
        hexText = input
        val parsed = parseAccentHex(input) ?: return
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(parsed.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2]
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom accent colour") },
        text = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(picked)
                        .testTag("accent_picker_preview")
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Hue", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    onValueChange = { newHue ->
                        hue = newHue
                        hexText = accentHex(Color.hsv(newHue, saturation, brightness))
                    },
                    valueRange = 0f..360f,
                    modifier = Modifier.testTag("accent_picker_hue")
                )
                Text("Saturation", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = saturation,
                    onValueChange = { newSat ->
                        saturation = newSat
                        hexText = accentHex(Color.hsv(hue, newSat, brightness))
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("accent_picker_saturation")
                )
                Text("Brightness", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = brightness,
                    onValueChange = { newVal ->
                        brightness = newVal
                        hexText = accentHex(Color.hsv(hue, saturation, newVal))
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("accent_picker_brightness")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = hexText,
                    onValueChange = ::syncFromHex,
                    label = { Text("Hex colour") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accent_picker_hex")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(picked) },
                modifier = Modifier.testTag("accent_picker_apply")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun accentHex(color: Color): String =
    String.format(java.util.Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun parseAccentHex(text: String): Color? {
    val cleaned = text.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val value = cleaned.toLongOrNull(16) ?: return null
    return Color(
        red = (value shr 16 and 0xFF).toInt(),
        green = (value shr 8 and 0xFF).toInt(),
        blue = (value and 0xFF).toInt()
    )
}
