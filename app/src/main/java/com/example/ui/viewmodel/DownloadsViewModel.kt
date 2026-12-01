package com.example.ui.viewmodel

import android.app.Application
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import com.example.data.offline.DownloadMeta
import com.example.data.offline.DownloadRegistry
import com.example.data.offline.DownloadUtil
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One Downloads-screen row: registry metadata joined with live Media3 state. */
data class DownloadItemUi(
    val meta: DownloadMeta,
    val state: Int,
    val percentDownloaded: Float,
    val bytesDownloaded: Long,
    val contentBytes: Long,
    val failureReason: Int
)

data class DownloadsUiState(
    val items: List<DownloadItemUi> = emptyList(),
    val totalBytes: Long = 0L,
    val isLoading: Boolean = true
)

/**
 * Merges the Media3 download index (state, progress, bytes) with the local
 * [DownloadRegistry] (titles and artwork) and exposes pause, resume, retry
 * and remove actions that forward to the download service.
 */
@OptIn(UnstableApi::class)
class DownloadsViewModel(application: Application) : AndroidViewModel(application) {

    private val app: Application = application
    private val downloadManager: DownloadManager = DownloadUtil.getDownloadManager(application)

    private val _state = MutableStateFlow(DownloadsUiState())
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    private val listener = object : DownloadManager.Listener {
        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?
        ) {
            refresh()
        }

        override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
            refresh()
        }

        override fun onDownloadsPausedChanged(
            downloadManager: DownloadManager,
            downloadsPaused: Boolean
        ) {
            refresh()
        }
    }

    init {
        downloadManager.addListener(listener)
        viewModelScope.launch {
            DownloadRegistry.entries(app).collect { refresh() }
        }
        // Progress percentages move faster than index-change callbacks on some
        // devices, so poll while anything is actively transferring.
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val active = _state.value.items.any {
                    it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED
                }
                if (active) refresh()
            }
        }
        refresh()
    }

    override fun onCleared() {
        downloadManager.removeListener(listener)
        super.onCleared()
    }

    fun pause(episodeId: String) = DownloadUtil.pauseDownload(app, episodeId)

    fun resume(episodeId: String) = DownloadUtil.resumeDownload(app, episodeId)

    fun retry(item: DownloadItemUi) = DownloadUtil.startDownload(app, item.meta)

    fun remove(episodeId: String) = DownloadUtil.removeDownload(app, episodeId)

    private fun refresh() {
        val byId = LinkedHashMap<String, Download>()
        try {
            downloadManager.downloadIndex.getDownloads().use { cursor ->
                while (cursor.moveToNext()) {
                    val download = cursor.download
                    byId[download.request.id] = download
                }
            }
        } catch (_: IOException) {
            // Index briefly unavailable (e.g. during a remove); keep prior rows.
            return
        }

        val items = mutableListOf<DownloadItemUi>()
        val seen = HashSet<String>()
        for (meta in DownloadRegistry.entries(app).value) {
            val download = byId[meta.episodeId] ?: continue
            seen += meta.episodeId
            items += download.toUi(meta)
        }
        // Downloads whose registry entry is gone (should not normally happen)
        // still surface with a best-effort label instead of vanishing.
        for ((id, download) in byId) {
            if (id in seen) continue
            val uri = download.request.uri
            val fallback = DownloadMeta(
                episodeId = id,
                animeId = "",
                animeTitle = "",
                episodeNumber = 0L,
                episodeTitle = uri.lastPathSegment ?: id,
                posterUrl = "",
                thumbnailUrl = "",
                streamUrl = uri.toString()
            )
            items += download.toUi(fallback)
        }

        val sorted = items.sortedWith(
            compareBy<DownloadItemUi> { it.meta.animeTitle.lowercase() }
                .thenBy { it.meta.episodeNumber }
                .thenBy { it.meta.episodeTitle.lowercase() }
        )
        val total = try {
            DownloadUtil.getCache(app).cacheSpace
        } catch (_: Exception) {
            sorted.sumOf { it.bytesDownloaded }
        }
        _state.update {
            it.copy(items = sorted, totalBytes = total, isLoading = false)
        }
    }

    private fun Download.toUi(meta: DownloadMeta): DownloadItemUi = DownloadItemUi(
        meta = meta,
        state = state,
        percentDownloaded = percentDownloaded,
        bytesDownloaded = bytesDownloaded,
        contentBytes = contentLength,
        failureReason = failureReason
    )
}
