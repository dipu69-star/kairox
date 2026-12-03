package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Episode
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistStatus
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.AnimeMetaBadge
import com.example.ui.components.EpisodeDownloadButton
import com.example.ui.components.EpisodeThumbnailCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerLoadingRow
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AnimeDetailViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailScreen(
    viewModel: AnimeDetailViewModel,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenEpisodesScreen: (animeId: String, seasonId: String?) -> Unit,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when (val current = detailState) {
            is UiState.Loading -> {
                // Static skeleton (1.5.0, de-animated in 1.5.1): backdrop
                // block + poster rows instead of a bare spinner while the
                // detail loads — flat placeholders, no shimmer animation.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    ShimmerLoadingRow()
                    ShimmerLoadingRow()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnifamErrorState(
                            message = current.message,
                            onRetry = { viewModel.loadInitialEpisodes() }
                        )
                        TextButton(onClick = onBack) {
                            Text("Go Back")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = current.data
                val anime = data.anime
                var synopsisExpanded by remember { mutableStateOf(false) }
                var showWatchlistMenu by remember { mutableStateOf(false) }
                val searchQuery by viewModel.episodeSearchQuery.collectAsStateWithLifecycle()
                val searchResults by viewModel.episodeSearchResults.collectAsStateWithLifecycle()
                val displayedEpisodes = searchResults ?: episodesState.episodes

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Hero backdrop (banner only; title block lives below it)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        ) {
                            AnifamAsyncImage(
                                url = anime.bannerUrl.ifBlank { anime.posterUrl },
                                contentDescription = "${anime.title} backdrop",
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x660B0B0E),
                                                Color(0x990B0B0E),
                                                MaterialTheme.colorScheme.background
                                            )
                                        )
                                    )
                            )
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x990B0B0E))
                                    .minimumInteractiveComponentSize()
                                    .testTag("anime_detail_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Title row (bookmark + favourite actions) + meta row + genre chips
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = anime.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (anime.alternateTitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = anime.alternateTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box {
                                    IconButton(
                                        onClick = { showWatchlistMenu = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("anime_detail_watchlist_button")
                                    ) {
                                        Icon(
                                            imageVector = if (data.watchlistStatus != null) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "Watchlist: ${data.watchlistStatus?.label ?: "not saved"}",
                                            tint = if (data.watchlistStatus != null) KairoxAccent else MaterialTheme.colorScheme.onBackground
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showWatchlistMenu,
                                        onDismissRequest = { showWatchlistMenu = false }
                                    ) {
                                        WatchlistStatus.entries.forEach { status ->
                                            DropdownMenuItem(
                                                text = { Text(status.label) },
                                                leadingIcon = {
                                                    if (data.watchlistStatus == status) {
                                                        Icon(Icons.Filled.Check, contentDescription = null, tint = KairoxAccent)
                                                    }
                                                },
                                                onClick = {
                                                    showWatchlistMenu = false
                                                    viewModel.setWatchlistStatus(anime, status)
                                                }
                                            )
                                        }
                                        if (data.watchlistStatus != null) {
                                            DropdownMenuItem(
                                                text = { Text("Remove from Watchlist", color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    showWatchlistMenu = false
                                                    viewModel.removeFromWatchlist(anime.id)
                                                }
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (data.isFavorite) KairoxAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (data.isFavorite) KairoxAccent else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.toggleFavorite(anime, data.isFavorite) },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("anime_detail_favorite_button")
                                    ) {
                                        Icon(
                                            imageVector = if (data.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = if (data.isFavorite) "Remove favorite" else "Add favorite",
                                            tint = if (data.isFavorite) KairoxAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Meta row: rating, year, status, and panel-provided
                            // type / age-rating badges (rendered only when set).
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (anime.rating > 0.0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = AnifamAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f", anime.rating),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                                if (anime.releaseYear > 0) {
                                    Text(
                                        text = "${anime.releaseYear}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (anime.status.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = anime.status.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (anime.type.isNotBlank()) {
                                    AnimeMetaBadge(text = anime.type)
                                }
                                if (anime.ageRating.isNotBlank()) {
                                    AnimeMetaBadge(text = anime.ageRating)
                                }
                            }

                            if (anime.genreNames.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    anime.genreNames.forEach { name ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Full-width Play (resume-aware, same logic as before)
                    item {
                        val resumeEntry = data.latestWatchedEntry
                        val firstEp = episodesState.episodes.firstOrNull()
                        val targetEpisodeId = resumeEntry?.episodeId ?: firstEp?.id
                        val targetStartPos = if (resumeEntry != null && !resumeEntry.completed) resumeEntry.positionMs else 0L

                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Button(
                                onClick = {
                                    if (targetEpisodeId != null) {
                                        onPlayEpisode(anime.id, targetEpisodeId, targetStartPos)
                                    }
                                },
                                enabled = targetEpisodeId != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KairoxAccent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("anime_detail_watch_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (resumeEntry != null && !resumeEntry.completed) {
                                        "Resume EP ${resumeEntry.episodeNumber}"
                                    } else if (firstEp != null) {
                                        "Watch Episode 1"
                                    } else {
                                        "No Episodes Yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }

                    // Synopsis with View more / Show less
                    if (anime.synopsis.isNotBlank()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = anime.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (synopsisExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (anime.synopsis.length > 140) {
                                    Text(
                                        text = if (synopsisExpanded) "Show less" else "View more",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clickable { synopsisExpanded = !synopsisExpanded }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Episodes header + season selector + episode search
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = "Episodes",
                            actionLabel = "Full List",
                            onActionClick = {
                                onOpenEpisodesScreen(anime.id, episodesState.selectedSeasonId)
                            }
                        )
                        if (data.seasons.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = episodesState.selectedSeasonId == null,
                                        onClick = { viewModel.selectSeason(null) },
                                        label = { Text("All Seasons") }
                                    )
                                }
                                items(data.seasons, key = { it.id }) { season ->
                                    FilterChip(
                                        selected = episodesState.selectedSeasonId == season.id,
                                        onClick = { viewModel.selectSeason(season.id) },
                                        label = {
                                            Text(season.title.ifBlank { "Season ${season.seasonNumber}" })
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = viewModel::setEpisodeSearchQuery,
                            placeholder = { Text("Search episode") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { viewModel.setEpisodeSearchQuery("") }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear episode search")
                                    }
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("episode_search_field")
                        )
                    }

                    // Episodes rail (horizontal thumbnail cards)
                    when {
                        episodesState.isLoading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = KairoxAccent)
                                }
                            }
                        }

                        episodesState.errorMessage != null && episodesState.episodes.isEmpty() -> {
                            item {
                                AnifamErrorState(
                                    message = episodesState.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadInitialEpisodes() }
                                )
                            }
                        }

                        displayedEpisodes.isEmpty() -> {
                            item {
                                if (searchResults != null) {
                                    AnifamEmptyState(
                                        title = "No Episodes Match",
                                        subtitle = "No episode title or number matches \"$searchQuery\"."
                                    )
                                } else {
                                    AnifamEmptyState(
                                        title = "No Episodes Published Yet",
                                        subtitle = "Episodes published for this series in the KaiRox Admin Dashboard will appear here."
                                    )
                                }
                            }
                        }

                        else -> {
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(displayedEpisodes, key = { it.id }) { ep ->
                                        EpisodeThumbnailCard(
                                            episode = ep,
                                            historyEntry = data.historyByEpisodeId[ep.id],
                                            onClick = {
                                                val history = data.historyByEpisodeId[ep.id]
                                                val pos = if (history != null && !history.completed) history.positionMs else 0L
                                                onPlayEpisode(anime.id, ep.id, pos)
                                            },
                                            animeTitle = anime.title,
                                            animePosterUrl = anime.posterUrl
                                        )
                                    }
                                }
                            }
                            if (episodesState.hasMore && searchResults == null) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = viewModel::loadMoreEpisodes,
                                            enabled = !episodesState.isLoadingMore,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text(if (episodesState.isLoadingMore) "Loading..." else "Load More Episodes")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodesListScreen(
    viewModel: AnimeDetailViewModel,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()

    val animeTitle = (detailState as? UiState.Success)?.data?.anime?.title ?: "Episodes"
    val animePosterUrl = (detailState as? UiState.Success)?.data?.anime?.posterUrl ?: ""
    val seasons = (detailState as? UiState.Success)?.data?.seasons.orEmpty()
    val historyMap = (detailState as? UiState.Success)?.data?.historyByEpisodeId.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(animeTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "Seasons & Episodes",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoxAccent
                        )
                    }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (seasons.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = episodesState.selectedSeasonId == null,
                            onClick = { viewModel.selectSeason(null) },
                            label = { Text("All Seasons") }
                        )
                    }
                    items(seasons, key = { it.id }) { season ->
                        FilterChip(
                            selected = episodesState.selectedSeasonId == season.id,
                            onClick = { viewModel.selectSeason(season.id) },
                            label = { Text(season.title.ifBlank { "Season ${season.seasonNumber}" }) }
                        )
                    }
                }
            }

            when {
                episodesState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KairoxAccent)
                    }
                }

                episodesState.episodes.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnifamEmptyState(
                            title = "No Episodes Found",
                            subtitle = "No published episodes available for this selection."
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(episodesState.episodes, key = { it.id }) { ep ->
                            EpisodeListRow(
                                episode = ep,
                                historyEntry = historyMap[ep.id],
                                onClick = {
                                    val h = historyMap[ep.id]
                                    val pos = if (h != null && !h.completed) h.positionMs else 0L
                                    onPlayEpisode(ep.animeId, ep.id, pos)
                                },
                                animeTitle = animeTitle,
                                animePosterUrl = animePosterUrl
                            )
                        }
                        if (episodesState.hasMore) {
                            item {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    OutlinedButton(onClick = viewModel::loadMoreEpisodes) {
                                        Text("Load More")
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

@Composable
fun EpisodeListRow(
    episode: Episode,
    historyEntry: WatchHistoryEntry?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animeTitle: String = "",
    animePosterUrl: String = ""
) {
    val progress = when {
        historyEntry == null -> 0f
        historyEntry.completed -> 1f
        historyEntry.durationMs > 0L -> (historyEntry.positionMs.toFloat() / historyEntry.durationMs.toFloat()).coerceIn(0f, 1f)
        else -> (historyEntry.progressPercent.toFloat() / 100f).coerceIn(0f, 1f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("episode_row_${episode.id}"),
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
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                AnifamAsyncImage(
                    url = episode.thumbnailUrl,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp),
                    shape = CircleShape,
                    color = Color(0xBB0B0B0E)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = KairoxAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = KairoxAccent,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "S${episode.seasonNumber} • Episode ${episode.episodeNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoxAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (episode.durationSeconds > 0L) {
                        Text(
                            text = formatDurationMs(episode.durationSeconds * 1000L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (historyEntry?.completed == true) {
                        Text(
                            text = "Watched",
                            style = MaterialTheme.typography.labelSmall,
                            color = KairoxAccent
                        )
                    }
                }
            }

            EpisodeDownloadButton(
                episode = episode,
                animeTitle = animeTitle,
                animePosterUrl = animePosterUrl,
                onPlayOffline = onClick
            )
        }
    }
}
