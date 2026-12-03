package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.DownloadItemUi
import com.example.ui.viewmodel.DownloadsViewModel
import java.util.Locale

/**
 * Offline downloads: every episode the user saved from an episode list, with
 * live progress and pause / resume / retry / remove actions. Tapping a
 * completed row opens the player, which reads the episode from the shared
 * download cache (no network needed).
 */
@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel,
    onPlayEpisode: (animeId: String, episodeId: String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Downloads")
                        Text(
                            text = if (state.items.isEmpty()) {
                                "Offline episodes"
                            } else {
                                "${state.items.size} saved · ${formatDownloadBytes(state.totalBytes)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoxAccent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            state.items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamEmptyState(
                        title = "No Downloads Yet",
                        subtitle = "Tap the download icon on any episode and it will appear here, ready to watch offline."
                    )
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    items(state.items, key = { it.meta.episodeId }) { item ->
                        DownloadRow(
                            item = item,
                            onPlay = {
                                if (item.meta.animeId.isNotBlank()) {
                                    onPlayEpisode(item.meta.animeId, item.meta.episodeId)
                                }
                            },
                            onPause = { viewModel.pause(item.meta.episodeId) },
                            onResume = { viewModel.resume(item.meta.episodeId) },
                            onRetry = { viewModel.retry(item) },
                            onRemove = { viewModel.remove(item.meta.episodeId) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun DownloadRow(
    item: DownloadItemUi,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    val meta = item.meta
    val isCompleted = item.state == Download.STATE_COMPLETED
    val isActive = item.state == Download.STATE_DOWNLOADING ||
        item.state == Download.STATE_QUEUED
    val percent = if (item.percentDownloaded >= 0f) {
        item.percentDownloaded
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = isCompleted, onClick = onPlay)
            .testTag("download_row_${meta.episodeId}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                AnifamAsyncImage(
                    url = meta.thumbnailUrl.ifBlank { meta.posterUrl },
                    contentDescription = meta.episodeTitle,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Downloaded",
                        tint = KairoxAccent,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                if (meta.animeTitle.isNotBlank()) {
                    Text(
                        text = meta.animeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = KairoxAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (meta.episodeNumber > 0L) {
                        "E${meta.episodeNumber} · ${meta.episodeTitle}"
                    } else {
                        meta.episodeTitle
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = downloadStateLabel(item, percent),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.state == Download.STATE_FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (isActive) {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (percent != null) {
                        LinearProgressIndicator(
                            progress = { (percent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = KairoxAccent
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = KairoxAccent
                        )
                    }
                }
            }

            when (item.state) {
                Download.STATE_DOWNLOADING, Download.STATE_QUEUED -> {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("download_pause_${meta.episodeId}")
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause download")
                    }
                }

                Download.STATE_STOPPED -> {
                    IconButton(
                        onClick = onResume,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("download_resume_${meta.episodeId}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Resume download")
                    }
                }

                Download.STATE_FAILED -> {
                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("download_retry_${meta.episodeId}")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Retry download")
                    }
                }
            }

            if (item.state != Download.STATE_REMOVING) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("download_remove_${meta.episodeId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Remove download",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun downloadStateLabel(item: DownloadItemUi, percent: Float?): String {
    return when (item.state) {
        Download.STATE_QUEUED -> "Queued"
        Download.STATE_STOPPED -> buildString {
            append("Paused")
            if (item.bytesDownloaded > 0L) {
                append(" · ")
                append(formatDownloadBytes(item.bytesDownloaded))
                if (item.contentBytes > 0L) {
                    append(" of ")
                    append(formatDownloadBytes(item.contentBytes))
                }
            }
        }

        Download.STATE_DOWNLOADING -> buildString {
            append("Downloading")
            if (percent != null) append(" · ${percent.toInt()}%")
            if (item.contentBytes > 0L) {
                append(" · ")
                append(formatDownloadBytes(item.bytesDownloaded))
                append(" of ")
                append(formatDownloadBytes(item.contentBytes))
            }
        }

        Download.STATE_COMPLETED -> "Downloaded · ${formatDownloadBytes(item.bytesDownloaded)}"
        Download.STATE_FAILED -> "Download failed — tap retry"
        Download.STATE_REMOVING -> "Removing…"
        Download.STATE_RESTARTING -> "Restarting…"
        else -> "Preparing…"
    }
}

internal fun formatDownloadBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
