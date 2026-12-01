package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.data.model.VideoAsset
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AnifamCyan
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

private data class QualityTrackOption(
    val id: String,
    val label: String,
    val isAuto: Boolean = false,
    val trackGroup: TrackGroup? = null,
    val trackIndex: Int = -1,
    val externalAsset: VideoAsset? = null
)

private data class SubtitleTrackOption(
    val id: String,
    val label: String,
    val isOff: Boolean = false,
    val trackGroup: TrackGroup? = null,
    val trackIndex: Int = -1
)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerErrorMessage by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }
    var volumeLevel by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var qualityOptions by remember { mutableStateOf<List<QualityTrackOption>>(emptyList()) }
    var selectedQualityLabel by remember { mutableStateOf("Auto") }
    var subtitleOptions by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }
    var selectedSubtitleLabel by remember { mutableStateOf("Off") }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var controlsTouchTick by remember { mutableIntStateOf(0) }

    val trackSelector = remember(context) { DefaultTrackSelector(context) }
    val exoPlayer = remember(context, trackSelector) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .build()
    }

    fun saveNow() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        if (dur > 0L || pos > 0L) {
            viewModel.savePlaybackProgress(pos, dur)
        }
    }

    // Handle Android back button: exit fullscreen first, otherwise save & navigate back
    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            saveNow()
            onBack()
        }
    }

    // Apply orientation and system bar hiding when toggling fullscreen
    DisposableEffect(isFullscreen, activity) {
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {}
    }

    // Restore portrait / normal system bars and release player on exit
    DisposableEffect(Unit) {
        onDispose {
            saveNow()
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            exoPlayer.release()
        }
    }

    // Auto-hide controls after 4 seconds while playing
    LaunchedEffect(controlsVisible, isPlaying, controlsTouchTick) {
        if (controlsVisible && isPlaying) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Attach ExoPlayer listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    saveNow()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    playerErrorMessage = null
                } else if (playbackState == Player.STATE_ENDED) {
                    saveNow()
                    val nextEp = state.nextEpisode
                    if (state.autoPlayNext && nextEp != null) {
                        viewModel.loadEpisode(nextEp.id, 0L)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerErrorMessage = error.localizedMessage ?: "Stream playback failed. Check your connection."
            }

            override fun onTracksChanged(tracks: Tracks) {
                val builtQualities = mutableListOf(
                    QualityTrackOption(id = "auto", label = "Auto", isAuto = true)
                )
                val seenLabels = hashSetOf("Auto")
                var activeQuality = "Auto"

                val builtSubtitles = mutableListOf(
                    SubtitleTrackOption(id = "off", label = "Off", isOff = true)
                )
                var activeSubtitle = "Off"

                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_VIDEO && group.isSupported) {
                        for (i in 0 until group.length) {
                            if (!group.isTrackSupported(i)) continue
                            val fmt = group.getTrackFormat(i)
                            val height = fmt.height
                            val bitrateKbps = if (fmt.bitrate > 0) fmt.bitrate / 1000 else 0
                            val label = when {
                                height > 0 && bitrateKbps > 0 -> "${height}p (${bitrateKbps} kbps)"
                                height > 0 -> "${height}p"
                                bitrateKbps > 0 -> "$bitrateKbps kbps"
                                else -> "Track ${i + 1}"
                            }
                            if (seenLabels.add(label)) {
                                builtQualities.add(
                                    QualityTrackOption(
                                        id = "hls_${height}_$i",
                                        label = label,
                                        trackGroup = group.mediaTrackGroup,
                                        trackIndex = i
                                    )
                                )
                            }
                            if (group.isTrackSelected(i) && exoPlayer.trackSelectionParameters.overrides.isNotEmpty()) {
                                activeQuality = label
                            }
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${i + 1}"
                            builtSubtitles.add(
                                SubtitleTrackOption(
                                    id = "text_${group.hashCode()}_$i",
                                    label = label,
                                    trackGroup = group.mediaTrackGroup,
                                    trackIndex = i
                                )
                            )
                            if (group.isTrackSelected(i)) {
                                activeSubtitle = label
                            }
                        }
                    }
                }

                // Append distinct Firestore videoAssets variants if present
                state.videoAssets.forEach { asset ->
                    val lbl = asset.qualityLabel.ifBlank {
                        if (asset.resolutionHeight > 0) "${asset.resolutionHeight}p" else "Stream"
                    }
                    if (asset.bestUrl.isNotBlank() && seenLabels.add(lbl)) {
                        builtQualities.add(
                            QualityTrackOption(
                                id = "asset_${asset.id}",
                                label = lbl,
                                externalAsset = asset
                            )
                        )
                    }
                }

                qualityOptions = builtQualities
                selectedQualityLabel = activeQuality
                subtitleOptions = builtSubtitles
                selectedSubtitleLabel = activeSubtitle
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Load MediaItem whenever activeStreamUrl or episode changes
    LaunchedEffect(state.activeStreamUrl, state.episode?.id) {
        val url = state.activeStreamUrl
        if (url.isBlank()) return@LaunchedEffect

        playerErrorMessage = null
        isBuffering = true

        val subtitleConfigs = state.subtitles.mapNotNull { sub ->
            if (sub.url.isBlank()) null
            else MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(sub.mimeType.ifBlank { "text/vtt" })
                .setLanguage(sub.languageCode)
                .setLabel(sub.label)
                .setSelectionFlags(if (sub.defaultTrack) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }

        val mediaItem = MediaItem.Builder()
            .setUri(url)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        exoPlayer.setMediaItem(mediaItem)
        if (state.resumePositionMs > 2000L) {
            exoPlayer.seekTo(state.resumePositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Periodic position polling & Firestore watchHistory sync (every 10 seconds)
    LaunchedEffect(exoPlayer, state.episode?.id) {
        var tick = 0
        while (true) {
            delay(500L)
            if (!isSeeking) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                if (dur > 0L) durationMs = dur
            }
            tick += 1
            if (tick % 20 == 0 && exoPlayer.isPlaying) {
                saveNow()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Surface Container
        Box(
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .aspectRatio(16f / 9f)
            }
        ) {
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AnifamCyan)
                    }
                }

                state.errorMessage != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnifamErrorState(
                            message = state.errorMessage.orEmpty(),
                            onRetry = viewModel::retry
                        )
                    }
                }

                else -> {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                controlsVisible = !controlsVisible
                                controlsTouchTick += 1
                            }
                    )

                    if (isBuffering && playerErrorMessage == null) {
                        CircularProgressIndicator(
                            color = AnifamCyan,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    if (playerErrorMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC070B14)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(
                                    text = playerErrorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = {
                                    playerErrorMessage = null
                                    exoPlayer.prepare()
                                    exoPlayer.playWhenReady = true
                                }) {
                                    Text("Retry Stream")
                                }
                            }
                        }
                    }

                    // Custom Controls Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = controlsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xBB000000),
                                            Color(0x44000000),
                                            Color(0xCC000000)
                                        )
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            // Top Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isFullscreen) isFullscreen = false
                                            else {
                                                saveNow()
                                                onBack()
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = Color.White
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = state.anime?.title ?: state.episode?.animeTitle ?: "KaiRox",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "S${state.episode?.seasonNumber ?: 1} E${state.episode?.episodeNumber ?: 1} • ${state.episode?.title.orEmpty()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AnifamCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (qualityOptions.size > 1) {
                                        IconButton(
                                            onClick = { showQualityDialog = true; controlsTouchTick += 1 },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("player_quality_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.HighQuality,
                                                contentDescription = "Video Quality",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    if (subtitleOptions.size > 1) {
                                        IconButton(
                                            onClick = { showSubtitleDialog = true; controlsTouchTick += 1 },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("player_subtitle_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ClosedCaption,
                                                contentDescription = "Subtitles",
                                                tint = if (selectedSubtitleLabel != "Off") AnifamCyan else Color.White
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showSpeedDialog = true; controlsTouchTick += 1 },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_speed_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Speed,
                                            contentDescription = "Playback Speed",
                                            tint = if (playbackSpeed != 1.0f) AnifamCyan else Color.White
                                        )
                                    }
                                    IconButton(
                                        onClick = { showVolumeDialog = true; controlsTouchTick += 1 },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_volume_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMuted || volumeLevel == 0f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Volume",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            // Center Transport Controls
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val prev = state.previousEpisode
                                        if (prev != null) {
                                            saveNow()
                                            viewModel.loadEpisode(prev.id)
                                        }
                                    },
                                    enabled = state.previousEpisode != null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_prev_episode")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = "Previous Episode",
                                        tint = if (state.previousEpisode != null) Color.White else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                        controlsTouchTick += 1
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_rewind_10")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay10,
                                        contentDescription = "Rewind 10 seconds",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = AnifamCyan,
                                    modifier = Modifier.size(58.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            controlsTouchTick += 1
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("player_play_pause_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color(0xFF04131B),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val target = (exoPlayer.currentPosition + 10_000L)
                                        exoPlayer.seekTo(if (durationMs > 0L) target.coerceAtMost(durationMs) else target)
                                        controlsTouchTick += 1
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_forward_10")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forward10,
                                        contentDescription = "Forward 10 seconds",
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val next = state.nextEpisode
                                        if (next != null) {
                                            saveNow()
                                            viewModel.loadEpisode(next.id)
                                        }
                                    },
                                    enabled = state.nextEpisode != null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_next_episode")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = "Next Episode",
                                        tint = if (state.nextEpisode != null) Color.White else Color.White.copy(alpha = 0.3f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            // Bottom Seek Bar + Fullscreen Toggle
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                Slider(
                                    value = if (isSeeking) seekSliderValue else {
                                        if (durationMs > 0L) (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                        else 0f
                                    },
                                    onValueChange = { value ->
                                        isSeeking = true
                                        seekSliderValue = value
                                        controlsTouchTick += 1
                                    },
                                    onValueChangeFinished = {
                                        if (durationMs > 0L) {
                                            val target = (seekSliderValue * durationMs).toLong()
                                            exoPlayer.seekTo(target)
                                            currentPositionMs = target
                                        }
                                        isSeeking = false
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = AnifamCyan,
                                        activeTrackColor = AnifamCyan,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("player_seek_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${formatDurationMs(currentPositionMs)} / ${formatDurationMs(durationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                        if (selectedQualityLabel != "Auto") {
                                            Text(
                                                text = selectedQualityLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AnifamCyan
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { isFullscreen = !isFullscreen },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_fullscreen_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                            contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Portrait details & episode queue below player
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    val ep = state.episode
                    if (ep != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = state.anime?.title ?: ep.animeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = AnifamCyan
                            )
                            Text(
                                text = "Episode ${ep.episodeNumber}: ${ep.title}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (ep.synopsis.isNotBlank()) {
                                Text(
                                    text = ep.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = "Quality: $selectedQualityLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = "Subtitles: $selectedSubtitleLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.siblingEpisodes.isNotEmpty()) {
                    item {
                        Text(
                            text = "Up Next in Season",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(state.siblingEpisodes, key = { it.id }) { sibling ->
                        val isCurrent = sibling.id == state.episode?.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!isCurrent) {
                                        saveNow()
                                        viewModel.loadEpisode(sibling.id)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) AnifamCyan else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "EP ${sibling.episodeNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else AnifamCyan
                                )
                                Text(
                                    text = sibling.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "PLAYING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quality Selection Dialog (Only actual available options)
    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Video Quality") },
            text = {
                Column {
                    qualityOptions.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedQualityLabel = option.label
                                    if (option.isAuto) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                            .build()
                                    } else if (option.trackGroup != null && option.trackIndex >= 0) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(
                                                TrackSelectionOverride(option.trackGroup, option.trackIndex)
                                            )
                                            .build()
                                    } else if (option.externalAsset != null) {
                                        saveNow()
                                        viewModel.selectVideoAssetStream(option.externalAsset)
                                    }
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedQualityLabel == option.label,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Close") }
            }
        )
    }

    // Subtitle Selection Dialog (Only actual available options)
    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Subtitles") },
            text = {
                Column {
                    subtitleOptions.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSubtitleLabel = option.label
                                    if (option.isOff) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                    } else if (option.trackGroup != null && option.trackIndex >= 0) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(
                                                TrackSelectionOverride(option.trackGroup, option.trackIndex)
                                            )
                                            .build()
                                    }
                                    showSubtitleDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedSubtitleLabel == option.label,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitleDialog = false }) { Text("Close") }
            }
        )
    }

    // Speed Selection Dialog
    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { speed ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playbackSpeed = speed
                                    exoPlayer.setPlaybackSpeed(speed)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = playbackSpeed == speed, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${speed}x")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    // Volume Control Dialog
    if (showVolumeDialog) {
        AlertDialog(
            onDismissRequest = { showVolumeDialog = false },
            title = { Text("Player Volume") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Slider(
                        value = if (isMuted) 0f else volumeLevel,
                        onValueChange = { v ->
                            volumeLevel = v
                            isMuted = v == 0f
                            exoPlayer.volume = v
                        },
                        valueRange = 0f..1f
                    )
                    TextButton(onClick = {
                        isMuted = !isMuted
                        exoPlayer.volume = if (isMuted) 0f else volumeLevel.coerceAtLeast(0.5f)
                    }) {
                        Text(if (isMuted) "Unmute" else "Mute")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVolumeDialog = false }) { Text("Done") }
            }
        )
    }
}
