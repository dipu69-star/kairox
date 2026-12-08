package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FavoriteEntry
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.model.WatchlistStatus
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.data.model.Anime
import com.example.ui.components.XAnimeCard
import com.example.ui.components.XChip
import com.example.ui.components.XEmptyState
import com.example.ui.components.XPosterArt
import com.example.ui.components.XScreenHeader
import com.example.ui.components.XSmallBadge
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.MyListData
import com.example.ui.viewmodel.MyListViewModel

@Composable
private fun SignInRequiredState(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            XEmptyState(
                title = "Sign in to use your list",
                subtitle = "Watchlist, favorites, watch history, and playback progress are saved to your account. Browsing and watching stays free without an account."
            )
            Button(
                onClick = onSignInClick,
                colors = ButtonDefaults.buttonColors(containerColor = KairoxAccent, contentColor = Color.White)
            ) { Text("Sign In") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    viewModel: MyListViewModel,
    isSignedIn: Boolean = true,
    onSignInClick: () -> Unit = {},
    onAnimeClick: (String) -> Unit,
    onExploreLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Watchlist", onBack = onBack)
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSignedIn) {
                SignInRequiredState(onSignInClick = onSignInClick)
            } else when (val current = state) {
                is UiState.Loading -> CircularProgressIndicator(color = KairoxAccent, modifier = Modifier.align(Alignment.Center))
                is UiState.Error -> AnifamErrorState(message = current.message, onRetry = viewModel::retry, modifier = Modifier.align(Alignment.Center))
                is UiState.Success -> WatchlistListContent(
                    entries = current.data.watchlist,
                    onAnimeClick = onAnimeClick,
                    onRemove = viewModel::removeFromWatchlist,
                    onExplore = onExploreLibrary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: MyListViewModel,
    isSignedIn: Boolean = true,
    onSignInClick: () -> Unit = {},
    onAnimeClick: (String) -> Unit,
    onExploreLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Favorites", onBack = onBack)
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSignedIn) {
                SignInRequiredState(onSignInClick = onSignInClick)
            } else when (val current = state) {
                is UiState.Loading -> CircularProgressIndicator(color = KairoxAccent, modifier = Modifier.align(Alignment.Center))
                is UiState.Error -> AnifamErrorState(message = current.message, onRetry = viewModel::retry, modifier = Modifier.align(Alignment.Center))
                is UiState.Success -> FavoritesListContent(
                    entries = current.data.favorites,
                    onAnimeClick = onAnimeClick,
                    onRemove = viewModel::removeFavorite,
                    onExplore = onExploreLibrary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchHistoryScreen(
    viewModel: MyListViewModel,
    isSignedIn: Boolean = true,
    onSignInClick: () -> Unit = {},
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onExploreLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Watch History", onBack = onBack) {
            if ((state as? UiState.Success)?.data?.watchHistory?.isNotEmpty() == true) {
                IconButton(onClick = viewModel::clearHistory) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Watch History")
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSignedIn) {
                SignInRequiredState(onSignInClick = onSignInClick)
            } else when (val current = state) {
                is UiState.Loading -> CircularProgressIndicator(color = KairoxAccent, modifier = Modifier.align(Alignment.Center))
                is UiState.Error -> AnifamErrorState(message = current.message, onRetry = viewModel::retry, modifier = Modifier.align(Alignment.Center))
                is UiState.Success -> WatchHistoryListContent(
                    entries = current.data.watchHistory,
                    emptyTitle = "No Watch History Yet",
                    emptySubtitle = "Episodes you watch on Android or KaiRox web appear here.",
                    onPlay = onPlayEpisode,
                    onDelete = viewModel::deleteHistoryEntry,
                    onExplore = onExploreLibrary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinueWatchingScreen(
    viewModel: MyListViewModel,
    isSignedIn: Boolean = true,
    onSignInClick: () -> Unit = {},
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onExploreLibrary: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Continue Watching", onBack = onBack)
        Box(modifier = Modifier.fillMaxSize()) {
            if (!isSignedIn) {
                SignInRequiredState(onSignInClick = onSignInClick)
            } else when (val current = state) {
                is UiState.Loading -> CircularProgressIndicator(color = KairoxAccent, modifier = Modifier.align(Alignment.Center))
                is UiState.Error -> AnifamErrorState(message = current.message, onRetry = viewModel::retry, modifier = Modifier.align(Alignment.Center))
                is UiState.Success -> WatchHistoryListContent(
                    entries = current.data.continueWatching,
                    emptyTitle = "Nothing to Resume",
                    emptySubtitle = "Start an episode to resume playback seamlessly across devices.",
                    onPlay = onPlayEpisode,
                    onDelete = viewModel::deleteHistoryEntry,
                    onExplore = onExploreLibrary
                )
            }
        }
    }
}

@Composable
private fun WatchlistListContent(
    entries: List<WatchlistEntry>,
    onAnimeClick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onExplore: () -> Unit
) {
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                XEmptyState(
                    title = "Your Watchlist Is Empty",
                    subtitle = "Bookmark anime series you plan to watch or are currently following."
                )
                Button(onClick = onExplore, colors = ButtonDefaults.buttonColors(containerColor = KairoxAccent, contentColor = Color.White)) { Text("Browse Library") }
            }
        }
        return
    }
    // AnimeX My List shelf grid: poster cards with status badge + remove menu.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        gridItems(entries, key = { it.id }) { item ->
            Column {
                Box {
                    XAnimeCard(
                        anime = Anime(id = item.animeId, title = item.animeTitle, posterUrl = item.posterUrl),
                        onClick = { onAnimeClick(item.animeId) },
                        width = 160
                    )
                    Box(modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
                        XSmallBadge(text = WatchlistStatus.fromSerialized(item.status).label.uppercase(), accent = true)
                    }
                }
                IconButton(onClick = { onRemove(item.animeId) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = "Remove from watchlist", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun FavoritesListContent(
    entries: List<FavoriteEntry>,
    onAnimeClick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onExplore: () -> Unit
) {
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                XEmptyState(
                    title = "No Favorites Yet",
                    subtitle = "Tap the heart on any anime detail page to add it to your favorites."
                )
                Button(onClick = onExplore, colors = ButtonDefaults.buttonColors(containerColor = KairoxAccent, contentColor = Color.White)) { Text("Browse Library") }
            }
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        gridItems(entries, key = { it.id }) { item ->
            Column {
                XAnimeCard(
                    anime = Anime(id = item.animeId, title = item.animeTitle, posterUrl = item.posterUrl),
                    onClick = { onAnimeClick(item.animeId) },
                    width = 160
                )
                IconButton(onClick = { onRemove(item.animeId) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = "Remove favorite", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WatchHistoryListContent(
    entries: List<WatchHistoryEntry>,
    emptyTitle: String,
    emptySubtitle: String,
    onPlay: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onDelete: (historyId: String) -> Unit,
    onExplore: () -> Unit
) {
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                XEmptyState(title = emptyTitle, subtitle = emptySubtitle)
                Button(onClick = onExplore, colors = ButtonDefaults.buttonColors(containerColor = KairoxAccent, contentColor = Color.White)) { Text("Browse Library") }
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(entries, key = { it.id }) { entry ->
            val progress = if (entry.durationMs > 0L) {
                (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                (entry.progressPercent.toFloat() / 100f).coerceIn(0f, 1f)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onPlay(
                            entry.animeId,
                            entry.episodeId,
                            if (entry.completed) 0L else entry.positionMs
                        )
                    },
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
                            .width(116.dp)
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        AnifamAsyncImage(
                            url = entry.thumbnailUrl.ifBlank { entry.posterUrl },
                            contentDescription = entry.animeTitle,
                            modifier = Modifier.fillMaxSize()
                        )
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume",
                            tint = KairoxAccent,
                            modifier = Modifier.align(Alignment.Center).size(28.dp)
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.BottomCenter),
                            color = KairoxAccent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.animeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "S${entry.seasonNumber} E${entry.episodeNumber} • ${entry.episodeTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (entry.completed) "Completed" else "${formatDurationMs(entry.positionMs)} watched",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoxAccent
                        )
                    }
                    IconButton(
                        onClick = { onDelete(entry.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove history entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
