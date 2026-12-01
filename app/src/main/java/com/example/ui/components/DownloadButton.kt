package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import com.example.data.model.Episode
import com.example.data.offline.DownloadMeta
import com.example.data.offline.DownloadUtil
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Download action for one episode, reflecting live Media3 state:
 * not downloaded (download icon), queued or downloading (progress ring with
 * the percentage, tap pauses), paused (tap resumes), failed (tap retries)
 * and completed (check, tap plays the episode offline). Works for guests —
 * downloads are local storage and need no account.
 */
@OptIn(UnstableApi::class)
@Composable
fun EpisodeDownloadButton(
    episode: Episode,
    animeTitle: String,
    animePosterUrl: String,
    onPlayOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val downloadManager = remember(context) { DownloadUtil.getDownloadManager(context) }

    var download by remember(episode.id) { mutableStateOf<Download?>(null) }
    val scope = rememberCoroutineScope()

    // The DownloadManager index is SQLite-backed, so it is never queried
    // during composition or on the main thread: the initial row loads off
    // the main thread, and the listener below keeps the state current.
    LaunchedEffect(episode.id) {
        download = withContext(Dispatchers.IO) {
            readDownload(downloadManager, episode.id)
        }
    }

    DisposableEffect(downloadManager, episode.id) {
        val listener = object : DownloadManager.Listener {
            override fun onDownloadChanged(
                manager: DownloadManager,
                changed: Download,
                finalException: Exception?
            ) {
                if (changed.request.id == episode.id) download = changed
            }

            override fun onDownloadRemoved(manager: DownloadManager, removed: Download) {
                if (removed.request.id == episode.id) download = null
            }
        }
        downloadManager.addListener(listener)
        onDispose { downloadManager.removeListener(listener) }
    }

    // Percent progress updates can outpace change callbacks; poll while active.
    val currentState = download?.state
    LaunchedEffect(currentState, episode.id) {
        if (currentState == Download.STATE_DOWNLOADING || currentState == Download.STATE_QUEUED) {
            while (true) {
                delay(800L)
                download = withContext(Dispatchers.IO) {
                    readDownload(downloadManager, episode.id)
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Denied is fine: the download proceeds, just without notifications. */ }

    fun startDownload() {
        val url = episode.bestStreamUrl
        if (url.isBlank()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        DownloadUtil.startDownload(
            context,
            DownloadMeta(
                episodeId = episode.id,
                animeId = episode.animeId,
                animeTitle = animeTitle.ifBlank { episode.animeTitle },
                episodeNumber = episode.episodeNumber,
                episodeTitle = episode.title,
                posterUrl = animePosterUrl,
                thumbnailUrl = episode.thumbnailUrl,
                streamUrl = url
            )
        )
        scope.launch {
            download = withContext(Dispatchers.IO) {
                readDownload(downloadManager, episode.id)
            }
        }
    }

    // No stream URL means nothing can be downloaded; render no button at all
    // rather than a control that would silently do nothing. (Checked here,
    // after every hook above, so hook order stays stable.)
    if (episode.bestStreamUrl.isBlank()) return

    val active = download
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            active == null -> {
                IconButton(
                    onClick = { startDownload() },
                    modifier = Modifier.testTag("episode_download_${episode.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Download episode ${episode.episodeNumber}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            active.state == Download.STATE_DOWNLOADING ||
                active.state == Download.STATE_QUEUED -> {
                val percent = active.percentDownloaded
                if (percent >= 0f) {
                    CircularProgressIndicator(
                        progress = { (percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 2.5.dp
                    )
                }
                IconButton(
                    onClick = { DownloadUtil.pauseDownload(context, episode.id) },
                    modifier = Modifier.testTag("episode_download_pause_${episode.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause download",
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (percent >= 0f) {
                    Text(
                        text = "${percent.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            active.state == Download.STATE_STOPPED -> {
                IconButton(
                    onClick = { DownloadUtil.resumeDownload(context, episode.id) },
                    modifier = Modifier.testTag("episode_download_resume_${episode.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            active.state == Download.STATE_COMPLETED -> {
                IconButton(
                    onClick = onPlayOffline,
                    modifier = Modifier.testTag("episode_downloaded_${episode.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Downloaded — play offline",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            active.state == Download.STATE_FAILED -> {
                IconButton(
                    onClick = { startDownload() },
                    modifier = Modifier.testTag("episode_download_retry_${episode.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Retry download",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun readDownload(downloadManager: DownloadManager, episodeId: String): Download? =
    try {
        downloadManager.downloadIndex.getDownload(episodeId)
    } catch (_: IOException) {
        null
    }
