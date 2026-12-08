package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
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
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.PlayerPipSession
import com.example.data.model.Episode
import com.example.data.model.EpisodeComment
import com.example.data.model.VideoAsset
import com.example.data.offline.DownloadUtil
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.EpisodeDownloadButton
import com.example.ui.components.XAvatarCircle
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.PlayerViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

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

private data class AudioTrackOption(
    val id: String,
    val label: String,
    val isDefault: Boolean = false,
    val trackGroup: TrackGroup? = null,
    val trackIndex: Int = -1
)

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onSignInClick: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Episode-comments compose box; reset whenever the episode changes.
    var episodeCommentText by remember(state.episode?.id) { mutableStateOf("") }
    val context = LocalContext.current
    val activity = context as? Activity

    // Opens straight into fullscreen landscape, like the reference player.
    var isFullscreen by remember { mutableStateOf(true) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerErrorMessage by remember { mutableStateOf<String?>(null) }
    // Playback position/duration are deliberately NOT held here: they are
    // polled inside PlayerSeekBar and SkipIntroOutroPills only, so the 500ms
    // tick never recomposes the whole player UI.
    var volumeLevel by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var qualityOptions by remember { mutableStateOf<List<QualityTrackOption>>(emptyList()) }
    var selectedQualityLabel by remember { mutableStateOf("Auto") }
    var subtitleOptions by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }
    var selectedSubtitleLabel by remember { mutableStateOf("Off") }
    var audioOptions by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var selectedAudioLabel by remember { mutableStateOf("Default") }

    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodesSheet by remember { mutableStateOf(false) }
    var controlsTouchTick by remember { mutableIntStateOf(0) }

    // Phase 4 additions: resize mode (Fit), lock mode, gesture feedback, PiP.
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var controlsLocked by remember { mutableStateOf(false) }
    var gestureIndicator by remember { mutableStateOf<String?>(null) }
    var isInPip by remember { mutableStateOf(false) }
    var dragIsBrightness by remember { mutableStateOf(true) }
    var dragStartValue by remember { mutableFloatStateOf(0f) }
    var dragCurrentValue by remember { mutableFloatStateOf(0f) }

    // Phase 4b: slim edge level indicators (reference style). Brightness is
    // mirrored in state so the left-edge indicator can render it whenever the
    // controls are visible, not only mid-drag.
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var isBrightnessDragging by remember { mutableStateOf(false) }
    var isVolumeDragging by remember { mutableStateOf(false) }

    val pipSupported = remember(activity) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
    }

    fun enterPip() {
        val act = activity ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                act.enterPictureInPictureMode(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                )
            } catch (_: Exception) {
                // Device refused PiP; playback continues in place.
            }
        }
    }

    val trackSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            // Start in English whenever an English audio track exists, even
            // when the file's first/default-flagged track is another
            // language (e.g. New Saga, whose first track is Hindi). A manual
            // pick in the audio dialog overrides this preference; when no
            // English track exists the selector falls back to the file's
            // own default track.
            parameters = buildUponParameters()
                .setPreferredAudioLanguage("eng")
                .build()
        }
    }
    val exoPlayer = remember(context, trackSelector) {
        // Fast start, steady stream: 500ms of buffer is enough for the
        // first frame, 2s to recover after a rebuffer, 10–30s buffered
        // ahead and a 30s back buffer so short stalls and -10s seeks do
        // not hit the network again. Time thresholds win over byte-size
        // thresholds on slow connections.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(10_000, 30_000, 500, 2_000)
            .setBackBuffer(30_000, false)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        // Read through the shared download cache: completed episode downloads
        // play offline, and streamed segments are reused on replay.
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DownloadUtil.getCacheDataSourceFactory(context)
        )
        // Decoder fallback: if the hardware decoder fails on an exotic
        // encode, retry with another (software) decoder instead of
        // stalling. Extension renderers are preferred when present so a
        // bundled extension decoder can take over where it helps.
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        ExoPlayer.Builder(context)
            .setRenderersFactory(renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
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

    // Restore orientation / normal system bars and release player on exit.
    // Orientation restore is skipped while the activity is in PiP so closing
    // or expanding the PiP window does not fight the player layout.
    DisposableEffect(Unit) {
        onDispose {
            saveNow()
            if (activity != null) {
                if (!activity.isInPictureInPictureMode) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
                val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            exoPlayer.release()
        }
    }

    // Track PiP mode so the custom overlay can hide itself inside the PiP window.
    DisposableEffect(activity) {
        val componentActivity = activity as? ComponentActivity
        if (componentActivity != null) {
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPip = info.isInPictureInPictureMode
            }
            componentActivity.addOnPictureInPictureModeChangedListener(listener)
            onDispose { componentActivity.removeOnPictureInPictureModeChangedListener(listener) }
        } else {
            onDispose {}
        }
    }

    // Tell MainActivity whether leaving the app should drop into PiP.
    DisposableEffect(state.episode?.id, state.errorMessage) {
        PlayerPipSession.active = state.episode != null && state.errorMessage == null
        onDispose { PlayerPipSession.active = false }
    }

    // Auto-hide controls after 3.5 seconds while playing (Netflix spec)
    LaunchedEffect(controlsVisible, isPlaying, controlsTouchTick) {
        if (controlsVisible && isPlaying) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Gesture feedback pill auto-clears
    LaunchedEffect(gestureIndicator) {
        if (gestureIndicator != null) {
            delay(900L)
            gestureIndicator = null
        }
    }

    // Seed the brightness indicator from the window's current override, if any
    LaunchedEffect(activity) {
        val b = activity?.window?.attributes?.screenBrightness ?: -1f
        if (b >= 0f) brightnessLevel = b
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

                val builtAudio = mutableListOf(
                    AudioTrackOption(id = "default", label = "Default", isDefault = true)
                )
                var activeAudio = "Default"
                var selectedAudioCandidate: String? = null
                val audioLabelCounts = mutableMapOf<String, Int>()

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
                    } else if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val langName = fmt.language
                                ?.takeIf { it.isNotBlank() && !it.equals("und", ignoreCase = true) }
                                ?.let { code ->
                                    runCatching { Locale(code).displayLanguage }
                                        .getOrNull()
                                        ?.takeIf { it.isNotBlank() }
                                }
                            // List audio tracks by language first so the
                            // choices read clearly ("Hindi", "English", …);
                            // duplicate languages get a number suffix so
                            // each row stays individually selectable.
                            val baseLabel = when {
                                langName != null -> langName
                                !fmt.label.isNullOrBlank() -> fmt.label!!
                                fmt.channelCount > 0 -> "Audio ${i + 1} (${fmt.channelCount}ch)"
                                else -> "Audio ${i + 1}"
                            }
                            val seen = (audioLabelCounts[baseLabel] ?: 0) + 1
                            audioLabelCounts[baseLabel] = seen
                            val label = if (seen > 1) "$baseLabel $seen" else baseLabel
                            builtAudio.add(
                                AudioTrackOption(
                                    id = "audio_${group.hashCode()}_$i",
                                    label = label,
                                    trackGroup = group.mediaTrackGroup,
                                    trackIndex = i
                                )
                            )
                            if (group.isTrackSelected(i)) {
                                selectedAudioCandidate = label
                            }
                        }
                    }
                }

                // The selected audio track only counts as a manual choice when
                // an override for one of the audio groups is actually set.
                if (selectedAudioCandidate != null &&
                    exoPlayer.trackSelectionParameters.overrides.keys.any { overriddenGroup ->
                        builtAudio.any { it.trackGroup == overriddenGroup }
                    }
                ) {
                    activeAudio = selectedAudioCandidate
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
                audioOptions = builtAudio
                selectedAudioLabel = activeAudio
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

    // Firestore watchHistory sync (every 10 seconds while playing). This
    // loop writes no Compose state — position polling for the UI lives
    // inside PlayerSeekBar / SkipIntroOutroPills.
    LaunchedEffect(exoPlayer, state.episode?.id) {
        while (true) {
            delay(10_000L)
            if (exoPlayer.isPlaying) {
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
            // Exactly ONE PlayerView for the screen's whole lifetime
            // (1.4.2 glitch fix): it used to live inside the `when` branch
            // below, so every loading/error transition destroyed and
            // recreated it — the surface detached/reattached and the whole
            // controls overlay remounted with it, flashing/flickering
            // around episode changes. The state branches now only swap
            // overlays ABOVE this stable surface. useController stays
            // false: the Compose overlay is the only control layer.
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
                update = { view -> view.resizeMode = resizeMode },
                modifier = Modifier.fillMaxSize()
            )

            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoxAccent)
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
                    // Touch layer above the video: tap toggles controls,
                    // double-tap seeks ∓10s, vertical drag adjusts
                    // brightness (left half) or volume (right half).
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(controlsLocked) {
                                detectTapGestures(
                                    onTap = {
                                        controlsVisible = !controlsVisible
                                        controlsTouchTick += 1
                                    },
                                    onDoubleTap = { offset ->
                                        if (!controlsLocked) {
                                            if (offset.x < size.width / 2f) {
                                                exoPlayer.seekTo(
                                                    (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                                )
                                                gestureIndicator = "-10s"
                                            } else {
                                                val target = exoPlayer.currentPosition + 10_000L
                                                val dur = exoPlayer.duration.coerceAtLeast(0L)
                                                exoPlayer.seekTo(
                                                    if (dur > 0L) target.coerceAtMost(dur) else target
                                                )
                                                gestureIndicator = "+10s"
                                            }
                                            controlsVisible = true
                                            controlsTouchTick += 1
                                        }
                                    }
                                )
                            }
                            .pointerInput(activity) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        if (!controlsLocked) {
                                            dragIsBrightness = offset.x < size.width / 2f
                                            dragStartValue = if (dragIsBrightness) {
                                                val b = activity?.window?.attributes?.screenBrightness ?: -1f
                                                if (b < 0f) 0.5f else b
                                            } else {
                                                exoPlayer.volume
                                            }
                                            dragCurrentValue = dragStartValue
                                            if (dragIsBrightness) {
                                                brightnessLevel = dragStartValue
                                                isBrightnessDragging = true
                                            } else {
                                                isVolumeDragging = true
                                            }
                                            controlsVisible = true
                                            controlsTouchTick += 1
                                        }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (!controlsLocked && size.height > 0) {
                                            dragCurrentValue =
                                                (dragCurrentValue - dragAmount / size.height).coerceIn(0f, 1f)
                                            if (dragIsBrightness) {
                                                val b = dragCurrentValue.coerceIn(0.01f, 1f)
                                                brightnessLevel = b
                                                val act = activity
                                                if (act != null) {
                                                    val attrs = act.window.attributes
                                                    attrs.screenBrightness = b
                                                    act.window.attributes = attrs
                                                }
                                            } else {
                                                volumeLevel = dragCurrentValue
                                                isMuted = dragCurrentValue <= 0f
                                                exoPlayer.volume = dragCurrentValue
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        isBrightnessDragging = false
                                        isVolumeDragging = false
                                    },
                                    onDragCancel = {
                                        isBrightnessDragging = false
                                        isVolumeDragging = false
                                    }
                                )
                            }
                    )

                    // Slim edge level indicators (reference style), kept
                    // inside a centre safe band (1.4.2 HUD fix): the band
                    // excludes the top bar and the bottom seek/control
                    // rows, and the track height scales with the available
                    // height, so the indicators can never overlap the top
                    // bar, the centre transport controls or the bottom
                    // "Speed / Fit / Episodes…" labels the way the old
                    // full-height centred layout did on short screens.
                    // Brightness shows with the controls and while
                    // dragging; volume shows while dragging.
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp, bottom = 116.dp)
                    ) {
                        // maxHeight here is the safe band between the bars;
                        // the track takes at most 60% of it, so the whole
                        // indicator always fits inside the band.
                        val hudTrackHeight = minOf(110.dp, maxHeight * 0.6f)
                        if (!isInPip && !controlsLocked && (controlsVisible || isBrightnessDragging)) {
                            VerticalLevelIndicator(
                                icon = Icons.Filled.WbSunny,
                                contentDescription = "Brightness",
                                fraction = brightnessLevel,
                                trackHeight = hudTrackHeight,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 16.dp)
                            )
                        }

                        if (!isInPip && isVolumeDragging) {
                            VerticalLevelIndicator(
                                icon = if (isMuted || volumeLevel == 0f) {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = "Volume",
                                fraction = if (isMuted) 0f else volumeLevel,
                                trackHeight = hudTrackHeight,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 16.dp)
                            )
                        }
                    }

                    // Transient centre feedback (seek flash / fit mode)
                    if (gestureIndicator != null && !isInPip) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xBB000000))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = gestureIndicator.orEmpty(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }

                    if (isBuffering && playerErrorMessage == null) {
                        CircularProgressIndicator(
                            color = KairoxAccent,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    if (playerErrorMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC0B0B0E)),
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

                    // Position polling (seek row + skip pills) only needs
                    // to run while something can consume it: playback is
                    // running, the controls are on screen, or the episode
                    // has a skip range the pills must watch for. Paused
                    // with controls hidden and no skip range = no polling,
                    // leaving the CPU to the decoders.
                    val episodeHasSkipRanges = state.episode?.let {
                        it.introStartSec != null || it.introEndSec != null ||
                            it.outroStartSec != null
                    } ?: false
                    val positionPollingActive =
                        isPlaying || controlsVisible || episodeHasSkipRanges

                    // Custom Controls Overlay (hidden in PiP and in lock mode)
                    // Fully-qualified call: the receiver-less overload must be used
                    // here because ColumnScope.AnimatedVisibility also matches.
                    androidx.compose.animation.AnimatedVisibility(
                        visible = controlsVisible && !isInPip && !controlsLocked,
                        enter = fadeIn(animationSpec = tween(250)),
                        exit = fadeOut(animationSpec = tween(250)),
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
                            // Top Bar (reference layout): back arrow alone on
                            // the left, centred title block, and only the PiP
                            // and Lock actions on the right.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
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
                                        .align(Alignment.CenterStart)
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 156.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = state.anime?.title ?: state.episode?.animeTitle ?: "KaiRox",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "E${state.episode?.episodeNumber ?: 1} · Episode ${state.episode?.episodeNumber ?: 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Row(
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    // Download for THIS episode: the shared
                                    // Part 1 button, so the icon always shows
                                    // the real state (download / % / paused /
                                    // completed) and acts on it.
                                    val currentEpisode = state.episode
                                    if (currentEpisode != null) {
                                        EpisodeDownloadButton(
                                            episode = currentEpisode,
                                            animeTitle = state.anime?.title
                                                ?: currentEpisode.animeTitle,
                                            animePosterUrl = state.anime?.posterUrl.orEmpty(),
                                            onPlayOffline = {
                                                gestureIndicator = "Playing from download"
                                            },
                                            modifier = Modifier.testTag("player_download_button")
                                        )
                                    }
                                    if (pipSupported) {
                                        IconButton(
                                            onClick = { enterPip(); controlsTouchTick += 1 },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("player_pip_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PictureInPictureAlt,
                                                contentDescription = "Picture in Picture",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            controlsLocked = true
                                            controlsVisible = true
                                            controlsTouchTick += 1
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_lock_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Lock controls",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            // Center Transport Controls (reference layout):
                            // -10s, a large plain play/pause, +10s. Nothing else.
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(44.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                        controlsTouchTick += 1
                                    },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("player_rewind_10")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay10,
                                        contentDescription = "Rewind 10 seconds",
                                        tint = Color.White,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }

                                // AnimeX theme: the play/pause button sits
                                // in a filled accent circle (64.dp, matching
                                // the theme player exactly).
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(KairoxAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            controlsTouchTick += 1
                                        },
                                        modifier = Modifier
                                            .size(64.dp)
                                            .testTag("player_play_pause_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        val target = exoPlayer.currentPosition + 10_000L
                                        val dur = exoPlayer.duration.coerceAtLeast(0L)
                                        exoPlayer.seekTo(if (dur > 0L) target.coerceAtMost(dur) else target)
                                        controlsTouchTick += 1
                                    },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("player_forward_10")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forward10,
                                        contentDescription = "Forward 10 seconds",
                                        tint = Color.White,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }

                            // Bottom (reference layout): slim seek row —
                            // track, remaining time, fullscreen toggle — then
                            // the labelled control row.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                            ) {
                                PlayerSeekBar(
                                    player = exoPlayer,
                                    isFullscreen = isFullscreen,
                                    pollingActive = positionPollingActive,
                                    onToggleFullscreen = { isFullscreen = !isFullscreen },
                                    onInteraction = { controlsTouchTick += 1 },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    PlayerControlButton(
                                        icon = Icons.Filled.Speed,
                                        label = "Speed (${if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x"})",
                                        tint = if (playbackSpeed != 1.0f) KairoxAccent else Color.White,
                                        onClick = { showSpeedDialog = true; controlsTouchTick += 1 },
                                        modifier = Modifier.testTag("player_speed_button")
                                    )
                                    PlayerControlButton(
                                        icon = Icons.Filled.AspectRatio,
                                        label = "Fit",
                                        onClick = {
                                            resizeMode = when (resizeMode) {
                                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            }
                                            gestureIndicator = when (resizeMode) {
                                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Fit: Fill"
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Fit: Zoom"
                                                else -> "Fit: Fit"
                                            }
                                            controlsTouchTick += 1
                                        },
                                        modifier = Modifier.testTag("player_fit_button")
                                    )
                                    PlayerControlButton(
                                        icon = Icons.Filled.PlaylistPlay,
                                        label = "Episodes",
                                        onClick = { showEpisodesSheet = true; controlsTouchTick += 1 },
                                        modifier = Modifier.testTag("player_episodes_button")
                                    )
                                    PlayerControlButton(
                                        icon = Icons.Filled.Subtitles,
                                        label = "Audio & Subtitles",
                                        tint = if (selectedSubtitleLabel != "Off" || selectedAudioLabel != "Default") KairoxAccent else Color.White,
                                        onClick = { showAudioSubtitleDialog = true; controlsTouchTick += 1 },
                                        modifier = Modifier.testTag("player_subtitle_button")
                                    )
                                    PlayerControlButton(
                                        icon = Icons.Filled.HighQuality,
                                        label = "Quality",
                                        tint = if (selectedQualityLabel != "Auto") KairoxAccent else Color.White,
                                        onClick = { showQualityDialog = true; controlsTouchTick += 1 },
                                        modifier = Modifier.testTag("player_quality_button")
                                    )
                                    PlayerControlButton(
                                        icon = Icons.Filled.SkipNext,
                                        label = "Next Ep.",
                                        enabled = state.nextEpisode != null,
                                        onClick = {
                                            val next = state.nextEpisode
                                            if (next != null) {
                                                saveNow()
                                                viewModel.loadEpisode(next.id)
                                            }
                                        },
                                        modifier = Modifier.testTag("player_next_episode_button")
                                    )
                                }
                            }
                        }
                    }

                    // Skip Intro / Skip Outro pills (1.4): rendered only
                    // when the episode actually carries the timestamps —
                    // no timestamps, no button. Sits bottom-right above
                    // the seek row; hidden in PiP and in lock mode. The
                    // pill composable polls the position itself, so it adds
                    // no recomposition pressure on the rest of the player.
                    if (!isInPip && !controlsLocked) {
                        SkipIntroOutroPills(
                            player = exoPlayer,
                            episode = state.episode,
                            hasNextEpisode = state.nextEpisode != null,
                            pollingActive = positionPollingActive,
                            onInteraction = { controlsTouchTick += 1 },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 16.dp,
                                    bottom = if (isFullscreen) 124.dp else 16.dp
                                )
                        )
                    }

                    // Lock mode: the only affordance is the unlock button.
                    if (controlsLocked && controlsVisible && !isInPip) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(12.dp)
                        ) {
                            IconButton(
                                onClick = { controlsLocked = false; controlsTouchTick += 1 },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0x990B0B0E))
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_unlock_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = "Unlock controls",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Episodes SIDE panel (1.4.2): replaces the old bottom
                    // sheet that covered the centre of the video. The panel
                    // slides in from the right edge (62% width max), the
                    // video keeps playing and stays visible on the left,
                    // and only the uncovered part is dimmed. Tapping the
                    // dimmed area or the close button dismisses it; the
                    // playing episode keeps its PLAYING highlight; tapping
                    // an episode plays it, exactly as before.
                    if (showEpisodesSheet && !isInPip) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.35f))
                                .clickable { showEpisodesSheet = false }
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showEpisodesSheet && !isInPip,
                        enter = androidx.compose.animation.slideInHorizontally(
                            animationSpec = tween(250)
                        ) { it },
                        exit = androidx.compose.animation.slideOutHorizontally(
                            animationSpec = tween(250)
                        ) { it },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(0.62f)
                    ) {
                        Surface(
                            color = Color(0xF515151B),
                            modifier = Modifier
                                .fillMaxSize()
                                // Swallow taps on panel dead space so they
                                // don't fall through to the gesture layer
                                // and toggle the controls behind the panel.
                                .pointerInput(Unit) {
                                    detectTapGestures(onTap = {})
                                }
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "Episodes",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { showEpisodesSheet = false }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close episodes",
                                            tint = Color.White
                                        )
                                    }
                                }
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(state.siblingEpisodes, key = { it.id }) { ep ->
                                        val isCurrent = ep.id == state.episode?.id
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    showEpisodesSheet = false
                                                    if (!isCurrent) {
                                                        saveNow()
                                                        viewModel.loadEpisode(ep.id)
                                                    }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = "EP ${ep.episodeNumber}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        KairoxAccent
                                                    }
                                                )
                                                Text(
                                                    text = ep.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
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
                                color = KairoxAccent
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
                                if (isCurrent) KairoxAccent else MaterialTheme.colorScheme.outlineVariant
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
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else KairoxAccent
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

                // Episode comments (1.4.7): the opinion thread of the
                // episode being watched. Switching episodes re-observes
                // the new episode's thread (PlayerViewModel).
                item {
                    Text(
                        text = "Comments (${state.episodeComments.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                when {
                    state.commentsLoading && state.episodeComments.isEmpty() -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = KairoxAccent)
                            }
                        }
                    }

                    state.commentsError != null && state.episodeComments.isEmpty() -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Comments could not be loaded.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { viewModel.retryComments() }) {
                                    Text("Retry", color = KairoxAccent)
                                }
                            }
                        }
                    }

                    state.episodeComments.isEmpty() -> {
                        item {
                            Text(
                                text = "No comments yet — share your opinion about this episode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    else -> {
                        items(state.episodeComments, key = { it.id }) { comment ->
                            EpisodeCommentRow(
                                comment = comment,
                                liked = comment.id in state.likedEpisodeCommentIds,
                                canDelete = state.isAdmin ||
                                    comment.authorId == viewModel.currentUserId,
                                onLike = {
                                    if (viewModel.isSignedIn) {
                                        viewModel.toggleEpisodeCommentLike(comment)
                                    } else {
                                        onSignInClick()
                                    }
                                },
                                onDelete = { viewModel.deleteEpisodeComment(comment) }
                            )
                        }
                    }
                }

                // Compose box — guests get the sign-in prompt instead
                // (they can still read every comment above).
                item {
                    if (viewModel.isSignedIn) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = episodeCommentText,
                                    onValueChange = {
                                        if (it.length <= 1000) episodeCommentText = it
                                    },
                                    placeholder = { Text("Share your opinion…") },
                                    maxLines = 3,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        viewModel.postEpisodeComment(episodeCommentText)
                                        episodeCommentText = ""
                                    },
                                    enabled = episodeCommentText.isNotBlank() &&
                                        !state.sendingComment
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send comment",
                                        tint = if (episodeCommentText.isNotBlank()) KairoxAccent
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val postError = state.commentError
                            if (postError != null) {
                                Text(
                                    text = postError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoxAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign in to comment")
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

    // Audio & Subtitles Selection Dialog (only actual available options)
    if (showAudioSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showAudioSubtitleDialog = false },
            title = { Text("Audio & Subtitles") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Audio",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoxAccent
                    )
                    audioOptions.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAudioLabel = option.label
                                    if (option.isDefault) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                            .build()
                                    } else if (option.trackGroup != null && option.trackIndex >= 0) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(
                                                TrackSelectionOverride(option.trackGroup, option.trackIndex)
                                            )
                                            .build()
                                    }
                                    showAudioSubtitleDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedAudioLabel == option.label,
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option.label)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Subtitles",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoxAccent
                    )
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
                                    showAudioSubtitleDialog = false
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
                TextButton(onClick = { showAudioSubtitleDialog = false }) { Text("Close") }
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

}

/**
 * Slim vertical level indicator in the reference player's style: an icon
 * above a thin track whose fill rises from the bottom with the level.
 * Used for brightness (left edge) and volume (right edge).
 */
@Composable
private fun VerticalLevelIndicator(
    icon: ImageVector,
    contentDescription: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    trackHeight: androidx.compose.ui.unit.Dp = 110.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    // Dark pill backdrop so the indicator reads as one HUD element and
    // stays legible over bright video (1.4.2 HUD fix).
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 7.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(trackHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(trackHeight * clamped)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun SkipRangePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = KairoxAccent,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * The seek row, isolated on purpose: it owns the 500ms position polling, so
 * position ticks recompose ONLY this row — never the whole player overlay.
 * Thin track with a round accent thumb, remaining time at the right and the
 * fullscreen toggle at the far right (reference layout).
 */
@OptIn(ExperimentalMaterial3Api::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSeekBar(
    player: ExoPlayer,
    isFullscreen: Boolean,
    pollingActive: Boolean,
    onToggleFullscreen: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var positionMs by remember(player) { mutableLongStateOf(0L) }
    var durationMs by remember(player) { mutableLongStateOf(0L) }
    var isSeeking by remember(player) { mutableStateOf(false) }
    var sliderValue by remember(player) { mutableFloatStateOf(0f) }

    LaunchedEffect(player, pollingActive) {
        // Paused, controls hidden and nothing else needs the position:
        // do not poll at all — the CPU belongs to the decoders.
        if (!pollingActive) return@LaunchedEffect
        // Refresh immediately so the row is right when polling resumes.
        positionMs = player.currentPosition.coerceAtLeast(0L)
        val initialDur = player.duration.coerceAtLeast(0L)
        if (initialDur > 0L) durationMs = initialDur
        while (true) {
            delay(500L)
            if (!isSeeking) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.coerceAtLeast(0L)
                if (dur > 0L) durationMs = dur
            }
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatDurationMs(
                if (isSeeking) (sliderValue * durationMs).toLong() else positionMs
            ),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Slider(
            value = if (isSeeking) sliderValue else {
                if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
            },
            onValueChange = { value ->
                isSeeking = true
                sliderValue = value
                onInteraction()
            },
            onValueChangeFinished = {
                if (durationMs > 0L) {
                    val target = (sliderValue * durationMs).toLong()
                    player.seekTo(target)
                    positionMs = target
                }
                isSeeking = false
            },
            colors = SliderDefaults.colors(
                thumbColor = KairoxAccent,
                activeTrackColor = KairoxAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(KairoxAccent)
                )
            },
            track = { sliderState ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.3f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(sliderState.value.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(KairoxAccent)
                    )
                }
            },
            modifier = Modifier
                .weight(1f)
                .testTag("player_seek_slider")
        )
        Text(
            text = "-" + formatDurationMs(
                (durationMs - (if (isSeeking) {
                    (sliderValue * durationMs).toLong()
                } else {
                    positionMs
                })).coerceAtLeast(0L)
            ),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        IconButton(
            onClick = onToggleFullscreen,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("player_fullscreen_button")
        ) {
            Icon(
                imageVector = if (isFullscreen) {
                    Icons.Filled.FullscreenExit
                } else {
                    Icons.Filled.Fullscreen
                },
                contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                tint = Color.White
            )
        }
    }
}

/**
 * Skip Intro / Skip Outro pills, isolated like the seek bar: the composable
 * polls the position itself (500ms) and keeps its per-episode skipped flags
 * keyed by episode id, so visibility changes never recompose the overlay.
 * Renders nothing unless the episode carries the timestamps and the playhead
 * is inside the range.
 */
@Composable
private fun SkipIntroOutroPills(
    player: ExoPlayer,
    episode: Episode?,
    hasNextEpisode: Boolean,
    pollingActive: Boolean,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var introSkipped by remember(episode?.id) { mutableStateOf(false) }
    var outroSkipped by remember(episode?.id) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableLongStateOf(0L) }
    var durationMs by remember(player) { mutableLongStateOf(0L) }

    val hasSkipRanges = episode?.introStartSec != null ||
        episode?.introEndSec != null || episode?.outroStartSec != null
    LaunchedEffect(player, episode?.id, pollingActive, hasSkipRanges) {
        // No timestamps on this episode means no pill can ever appear, and
        // when the shared polling flag is off (paused, controls hidden, no
        // skip range) the loop stays stopped entirely.
        if (!pollingActive || !hasSkipRanges) return@LaunchedEffect
        while (true) {
            delay(500L)
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val dur = player.duration.coerceAtLeast(0L)
            if (dur > 0L) durationMs = dur
        }
    }

    val introStartMs = episode?.introStartSec?.times(1000L)
    val introEndMs = episode?.introEndSec?.times(1000L)
    val outroStartMs = episode?.outroStartSec?.times(1000L)
    val inIntroRange = introStartMs != null && introEndMs != null &&
        introEndMs > introStartMs && !introSkipped &&
        positionMs >= introStartMs && positionMs < introEndMs
    val inOutroRange = outroStartMs != null && !outroSkipped &&
        durationMs > 0L &&
        positionMs >= outroStartMs && positionMs < durationMs

    if (inIntroRange && introEndMs != null) {
        SkipRangePill(
            label = "Skip Intro",
            onClick = {
                introSkipped = true
                player.seekTo(introEndMs)
                positionMs = introEndMs
                onInteraction()
            },
            modifier = modifier.testTag("player_skip_intro_button")
        )
    } else if (inOutroRange) {
        SkipRangePill(
            label = if (hasNextEpisode) "Next Episode" else "Skip Outro",
            onClick = {
                outroSkipped = true
                // Seek to the very end so the existing STATE_ENDED /
                // autoplay-next flow in the player listener takes over.
                if (durationMs > 0L) {
                    player.seekTo(durationMs)
                    positionMs = durationMs
                }
                onInteraction()
            },
            modifier = modifier.testTag("player_skip_outro_button")
        )
    }
}

@Composable
private fun PlayerControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.White
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .minimumInteractiveComponentSize()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.3f),
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------
// Episode comments (1.4.7) — row, avatar and time helpers mirroring
// the community CommentRow in CommunityScreens.kt.
// ---------------------------------------------------------------

@Composable
private fun EpisodeCommentRow(
    comment: EpisodeComment,
    liked: Boolean,
    canDelete: Boolean,
    onLike: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        EpisodeCommentAvatar(name = comment.authorName, photoUrl = comment.authorPhotoUrl)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatEpisodeCommentTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = comment.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onLike,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (liked) "Unlike comment" else "Like comment",
                        tint = if (liked) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (comment.likeCount > 0L) {
                    Text(
                        text = comment.likeCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (liked) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (canDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete comment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EpisodeCommentAvatar(name: String, photoUrl: String) {
    XAvatarCircle(name = name, size = 32, photoUrl = photoUrl)
}

private fun formatEpisodeCommentTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "now"
    val diffMs = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMs < 60_000L) return "now"
    val minutes = diffMs / 60_000L
    if (minutes < 60L) return "${minutes}m ago"
    val hours = minutes / 60L
    if (hours < 24L) return "${hours}h ago"
    val days = hours / 24L
    if (days < 7L) return "${days}d ago"
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(timestamp.toDate())
}
