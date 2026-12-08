package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.KaiRoxStatItem
import com.example.ui.components.XChip
import com.example.ui.components.XEmptyState
import com.example.ui.components.XPosterArt
import com.example.ui.components.XSectionHeader
import com.example.ui.components.XSmallBadge
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.LibraryHubData
import com.example.ui.viewmodel.LibraryHubViewModel
import com.example.ui.viewmodel.LibraryItem
import com.example.ui.viewmodel.LibraryShelf

/**
 * My List (the 1.7.0 Library hub, renamed in 1.8.0 when it became
 * the AniFam-style My List tab): the user's collection organised
 * into Watching / Completed / Plan to Watch / On Hold / Dropped /
 * Favorites shelves over the existing watchlist + favorites +
 * on-device shelf data, with watch stats, a Continue Watching rail,
 * per-title shelf moves, and the recent watch history. On Hold /
 * Dropped live in on-device storage (see UserPreferencesDataStore);
 * the other shelves are the account lists.
 */
@Composable
fun LibraryHubScreen(
    viewModel: LibraryHubViewModel,
    onAnimeClick: (animeId: String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onSignInClick: () -> Unit,
    onOpenDownloads: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedShelf by remember { mutableStateOf<LibraryShelf?>(null) }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = uiState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    LibraryTitle(onOpenDownloads = onOpenDownloads)
                    AnifamEmptyState(
                        title = "Couldn't load your library",
                        subtitle = current.message
                    )
                }
            }

            is UiState.Success -> {
                LibraryContent(
                    data = current.data,
                    selectedShelf = selectedShelf,
                    onSelectShelf = { selectedShelf = it },
                    onAnimeClick = onAnimeClick,
                    onPlayEpisode = onPlayEpisode,
                    onSignInClick = onSignInClick,
                    onOpenDownloads = onOpenDownloads,
                    onMove = { item, shelf -> viewModel.moveToShelf(item, shelf) },
                    onRemove = { item -> viewModel.removeItem(item) },
                    onClearHistory = { viewModel.clearHistory() }
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

/** AnimeX theme title row (1.9.1): "My List" headline + Downloads shortcut. */
@Composable
private fun LibraryTitle(onOpenDownloads: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "My List",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onOpenDownloads) {
            Icon(Icons.Filled.Download, contentDescription = "Downloads")
        }
    }
}

@Composable
private fun LibraryContent(
    data: LibraryHubData,
    selectedShelf: LibraryShelf?,
    onSelectShelf: (LibraryShelf?) -> Unit,
    onAnimeClick: (animeId: String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onSignInClick: () -> Unit,
    onOpenDownloads: () -> Unit,
    onMove: (LibraryItem, LibraryShelf) -> Unit,
    onRemove: (LibraryItem) -> Unit,
    onClearHistory: () -> Unit
) {
    val visibleItems = selectedShelf?.let { data.itemsFor(it) } ?: data.items

    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            LibraryTitle(onOpenDownloads = onOpenDownloads)
        }

        if (!data.signedIn) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSignInClick() }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Sign in to sync your library",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Watching, Completed and Plan to Watch sync with your " +
                                "account. On Hold and Dropped shelves stay on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sign in",
                            style = MaterialTheme.typography.labelLarge,
                            color = KairoxAccent
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KaiRoxStatItem(value = data.items.size.toString(), label = "Titles")
                    KaiRoxStatItem(value = data.episodesWatched.toString(), label = "Episodes seen")
                    KaiRoxStatItem(value = data.completedEpisodes.toString(), label = "Completed")
                    KaiRoxStatItem(
                        value = data.continueWatching.size.toString(),
                        label = "In progress"
                    )
                    KaiRoxStatItem(
                        value = data.countFor(LibraryShelf.FAVORITES).toString(),
                        label = "Favorites"
                    )
                }
            }
        }

        if (data.continueWatching.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    XSectionHeader(title = "Continue Watching")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(data.continueWatching.take(12), key = { it.episodeId }) { entry ->
                            ContinueCard(
                                entry = entry,
                                onClick = {
                                    onPlayEpisode(entry.animeId, entry.episodeId, entry.positionMs)
                                }
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    XChip(label = "All (${data.items.size})", active = selectedShelf == null) { onSelectShelf(null) }
                }
                items(LibraryShelf.entries, key = { it.name }) { shelf ->
                    XChip(label = "${shelf.label} (${data.countFor(shelf)})", active = selectedShelf == shelf) { onSelectShelf(shelf) }
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                XEmptyState(
                    title = when (selectedShelf) {
                        null -> "Your library is empty"
                        LibraryShelf.WATCHING -> "Nothing in Watching yet"
                        LibraryShelf.COMPLETED -> "No completed titles yet"
                        LibraryShelf.PLAN_TO_WATCH -> "No planned titles yet"
                        LibraryShelf.ON_HOLD -> "Nothing on hold"
                        LibraryShelf.DROPPED -> "Nothing dropped"
                        LibraryShelf.FAVORITES -> "No favorites yet"
                    },
                    subtitle = "Open any anime and use My List or the heart to add it here."
                )
            }
        } else {
            items(visibleItems, key = { it.animeId + it.shelf.name }) { item ->
                LibraryGridItem(
                    item = item,
                    onClick = { onAnimeClick(item.animeId) },
                    onMove = { shelf -> onMove(item, shelf) },
                    onRemove = { onRemove(item) }
                )
            }
        }

        if (selectedShelf == null && data.history.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Spacer(modifier = Modifier.height(4.dp))
                    XSectionHeader(
                        title = "Recently Watched",
                        action = "Clear",
                        onAction = onClearHistory
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        data.history.take(15).forEach { entry ->
                            HistoryRow(
                                entry = entry,
                                onClick = {
                                    onPlayEpisode(
                                        entry.animeId,
                                        entry.episodeId,
                                        entry.positionMs
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryGridItem(
    item: LibraryItem,
    onClick: () -> Unit,
    onMove: (LibraryShelf) -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onClick() }
        ) {
            XPosterArt(
                anime = Anime(id = item.animeId, title = item.animeTitle, posterUrl = item.posterUrl),
                modifier = Modifier.fillMaxSize(),
                showTitle = false
            )
            Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                XSmallBadge(text = item.shelf.label.uppercase(), accent = true)
            }
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Library options",
                    tint = Color.White,
                    modifier = Modifier
                        .background(Color(0x800B0B0E), RoundedCornerShape(50))
                        .padding(4.dp)
                        .size(16.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                LibraryShelf.entries
                    .filter { it != item.shelf && it != LibraryShelf.FAVORITES }
                    .forEach { shelf ->
                        DropdownMenuItem(
                            text = { Text("Move to ${shelf.label}") },
                            onClick = { menuOpen = false; onMove(shelf) }
                        )
                    }
                DropdownMenuItem(
                    text = { Text("Remove from Library") },
                    onClick = { menuOpen = false; onRemove() }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.animeTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.shelf.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = KairoxAccent
        )
    }
}

@Composable
private fun ContinueCard(entry: WatchHistoryEntry, onClick: () -> Unit) {
    val progress = entryProgress(entry)
    Column(
        modifier = Modifier
            .width(220.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AnifamAsyncImage(
                url = entry.thumbnailUrl.ifBlank { entry.posterUrl },
                contentDescription = entry.animeTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x990B0B0E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Resume",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = KairoxAccent,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.animeTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "S${entry.seasonNumber} E${entry.episodeNumber}" +
                if (entry.episodeTitle.isNotBlank()) " • ${entry.episodeTitle}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun entryProgress(entry: WatchHistoryEntry): Float =
    if (entry.durationMs > 0L) {
        (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        (entry.progressPercent.toFloat() / 100f).coerceIn(0f, 1f)
    }

@Composable
private fun HistoryRow(entry: WatchHistoryEntry, onClick: () -> Unit) {
    val progress = entryProgress(entry)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(104.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AnifamAsyncImage(
                url = entry.thumbnailUrl.ifBlank { entry.posterUrl },
                contentDescription = entry.animeTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x990B0B0E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Resume",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = KairoxAccent,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.animeTitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.episodeTitle.ifBlank { "Episode ${entry.episodeNumber}" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "S${entry.seasonNumber} E${entry.episodeNumber}" +
                    if (entry.completed) " • Completed" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
