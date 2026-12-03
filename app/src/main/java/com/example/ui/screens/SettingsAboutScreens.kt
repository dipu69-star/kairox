package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.ui.theme.ACCENT_PRESETS
import com.example.ui.theme.KairoxAccent
import com.example.ui.theme.accentColorFromArgb
import com.example.ui.viewmodel.ProfileSettingsViewModel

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
                title = { Text("Settings") },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            color = KairoxAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ThemeMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.updateThemeMode(mode) }
                                    .padding(vertical = 6.dp)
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
                        // Accent colour (1.5.1): presets + a fully custom
                        // picker. Applies live across the whole app and is
                        // stored locally (DataStore), so it survives
                        // restarts. Electric Violet is the default.
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Accent colour",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Used for buttons, highlights and progress bars across the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AccentSwatchGrid(
                            currentArgb = currentAccentArgb,
                            onPick = { color ->
                                viewModel.updateAccentColor(color.toArgb().toLong())
                            }
                        )
                    }
                }
            }

            // Playback Quality
            item {
                val qualities = listOf("Auto", "1080p", "720p", "480p")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Preferred Video Quality",
                            style = MaterialTheme.typography.titleMedium,
                            color = KairoxAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            qualities.forEach { q ->
                                FilterChip(
                                    selected = currentQuality == q,
                                    onClick = { viewModel.updatePreferredQuality(q) },
                                    label = { Text(q) }
                                )
                            }
                        }
                    }
                }
            }

            // Preferred Subtitles
            item {
                val langs = listOf("off" to "Off", "en" to "English", "ja" to "Japanese", "es" to "Spanish")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Preferred Subtitle Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = KairoxAccent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            langs.forEach { (code, label) ->
                                FilterChip(
                                    selected = currentSub == code,
                                    onClick = { viewModel.updatePreferredSubtitleLang(code) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Auto-Play Next
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Play Next Episode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Automatically start the next episode when playback ends",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoPlayNext,
                            onCheckedChange = viewModel::updateAutoPlayNext,
                            modifier = Modifier.testTag("settings_autoplay_switch")
                        )
                    }
                }
            }
        }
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
                title = { Text("About KaiRox") },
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
                Image(
                    painter = painterResource(id = R.drawable.ic_anifam_logo),
                    contentDescription = "KaiRox Logo",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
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

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = KairoxAccent)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Accent colour swatches (1.5.1): the preset row plus a "Custom" swatch
 * that opens [AccentPickerDialog]. Plain circles and one static sweep
 * gradient on the Custom swatch — no animations, per the Classic Light
 * brief. The selected swatch carries a bold ring and a check mark.
 */
@Composable
private fun AccentSwatchGrid(
    currentArgb: Long,
    onPick: (Color) -> Unit
) {
    val current = accentColorFromArgb(currentArgb)
    val currentArgbInt = current.toArgb()
    val isCustomSelected = ACCENT_PRESETS.none { it.color.toArgb() == currentArgbInt }
    var showPicker by remember { mutableStateOf(false) }

    // null cell = the Custom swatch, appended after the presets.
    val cells: List<Color?> = ACCENT_PRESETS.map { it.color } + listOf(null)
    val labels: List<String> = ACCENT_PRESETS.map { it.label } + listOf("Custom")

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        cells.chunked(5).forEachIndexed { rowIndex, rowCells ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowCells.forEachIndexed { colIndex, cellColor ->
                    val index = rowIndex * 5 + colIndex
                    AccentSwatch(
                        color = cellColor,
                        label = labels[index],
                        selected = if (cellColor != null) {
                            cellColor.toArgb() == currentArgbInt
                        } else {
                            isCustomSelected
                        },
                        onClick = {
                            if (cellColor != null) onPick(cellColor) else showPicker = true
                        }
                    )
                }
            }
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
 * Custom accent picker (1.5.1): three plain sliders (hue / saturation /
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
