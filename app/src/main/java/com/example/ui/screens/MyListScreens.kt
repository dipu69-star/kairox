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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        AnifamEmptyState(
            title = "Sign in to use your list",
            subtitle = "Watchlist, favorites, watch history, and playback progress are saved to your account. Browsing and watching stays free without an account.",
            actionLabel = "Sign In",
            onActionClick = onSignInClick
        )
    }
}

@Composable
fun MyListHubScreen(
    viewModel: MyListViewModel,
    isSignedIn: Boolean = true,
    onSignInClick: () -> Unit = {},
    initialTab: Int = 0,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onExploreLibrary: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val tabs = listOf("Watchlist", "Favorites", "Continue", "History")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "My Collection",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedTab == 3 && (state as? UiState.Success)?.data?.watchHistory?.isNotEmpty() == true) {
                    TextButton(onClick = viewModel::clearHistory) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = KairoxAccent,
                edgePadding = 16.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("mylist_tab_${label.lowercase()}")
                    )
                }
            }

            if (!isSignedIn) {
                SignInRequiredState(onSignInClick = onSignInClick)
            } else when (val current = state) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoxAccent)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnifamErrorState(message = current.message, onRetry = viewModel::retry)
                    }
                }
                is UiState.Success -> {
                    val data: MyListData = current.data
                    when (selectedTab) {
                        0 -> WatchlistListContent(
                            entries = data.watchlist,
                            onAnimeClick = onAnimeClick,
                            onRemove = viewModel::removeFromWatchlist,
                            onExplore = onExploreLibrary
                        )
                        1 -> FavoritesListContent(
                            entries = data.favorites,
                            onAnimeClick = onAnimeClick,
                            onRemove = viewModel::removeFavorite,
                            onExplore = onExploreLibrary
                        )
                        2 -> WatchHistoryListContent(
                            entries = data.continueWatching,
                            emptyTitle = "Nothing to Resume",
                            emptySubtitle = "Episodes you start watching will appear here so you can pick up anytime.",
                            onPlay = onPlayEpisode,
                            onDelete = viewModel::deleteHistoryEntry,
                            onExplore = onExploreLibrary
                        )
                        else -> WatchHistoryListContent(
                            entries = data.watchHistory,
                            emptyTitle = "No Watch History Yet",
                            emptySubtitle = "Your watched episodes and playback progress sync here automatically.",
                            onPlay = onPlayEpisode,
                            onDelete = viewModel::deleteHistoryEntry,
                            onExplore = onExploreLibrary
                        )
                    }
                }
            }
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Watchlist") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favorites") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Watch History") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if ((state as? UiState.Success)?.data?.watchHistory?.isNotEmpty() == true) {
                        IconButton(onClick = viewModel::clearHistory, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Watch History")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Continue Watching") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
            AnifamEmptyState(
                title = "Your Watchlist Is Empty",
                subtitle = "Bookmark anime series you plan to watch or are currently following.",
                actionLabel = "Browse Library",
                onActionClick = onExplore
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(entries, key = { it.id }) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAnimeClick(item.animeId) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnifamAsyncImage(
                        url = item.posterUrl,
                        contentDescription = item.animeTitle,
                        modifier = Modifier
                            .width(64.dp)
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.animeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = WatchlistStatus.fromSerialized(item.status).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onRemove(item.animeId) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove from watchlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
            AnifamEmptyState(
                title = "No Favorites Yet",
                subtitle = "Tap the heart on any anime detail page to add it to your favorites.",
                actionLabel = "Browse Library",
                onActionClick = onExplore
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(entries, key = { it.id }) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onAnimeClick(item.animeId) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnifamAsyncImage(
                        url = item.posterUrl,
                        contentDescription = item.animeTitle,
                        modifier = Modifier
                            .width(64.dp)
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = item.animeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onRemove(item.animeId) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Remove favorite",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
            AnifamEmptyState(
                title = emptyTitle,
                subtitle = emptySubtitle,
                actionLabel = "Browse Library",
                onActionClick = onExplore
            )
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
