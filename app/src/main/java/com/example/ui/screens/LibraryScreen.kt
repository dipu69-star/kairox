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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.UiState
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.XChip
import com.example.ui.components.XPosterArt
import com.example.ui.components.XScreenHeader
import com.example.ui.components.XSmallBadge
import com.example.ui.components.xGradientFor
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.LibrarySort
import com.example.ui.viewmodel.LibraryViewModel
import java.util.Locale

/**
 * Library / Genres / Trending / Latest Releases (1.9.0, AnimeX
 * theme): poster grids and ranked rails built from the shared
 * AnimeX components, wired to the same LibraryViewModel state and
 * callbacks as before.
 */

/** AnimeX-style poster card that fills its grid cell. */
@Composable
private fun XGridAnimeCard(anime: Anime, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            XPosterArt(anime, Modifier.fillMaxSize())
            if (anime.type.isNotBlank()) {
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    XSmallBadge(anime.type.uppercase(Locale.US))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            anime.title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Star, null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                buildString {
                    if (anime.rating > 0.0) append("${anime.rating} · ")
                    if (anime.releaseYear > 0L) append("${anime.releaseYear} · ")
                    append(anime.status.replaceFirstChar { it.uppercase() })
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AnimeLibraryScreen(
    viewModel: LibraryViewModel,
    widthSizeClass: WindowWidthSizeClass,
    onAnimeClick: (String) -> Unit,
    onOpenGenres: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val columns = when (widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 5
        WindowWidthSizeClass.Medium -> 3
        else -> 2
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Anime Library",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenGenres,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_genres_button")
                ) {
                    Icon(Icons.Filled.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Genres")
                }
                IconButton(
                    onClick = viewModel::loadInitialPage,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("library_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh library")
                }
            }
        }

        // Sort + Status filters (AnimeX chips)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LibrarySort.entries) { sort ->
                Box(modifier = Modifier.testTag("library_sort_${sort.name.lowercase()}")) {
                    XChip(
                        label = sort.label,
                        active = state.sort == sort,
                        onClick = { viewModel.selectSort(sort) }
                    )
                }
            }
            item {
                Box(modifier = Modifier.testTag("library_status_ongoing")) {
                    XChip(
                        label = "Ongoing",
                        active = state.selectedStatus == "ongoing",
                        onClick = {
                            viewModel.selectStatus(if (state.selectedStatus == "ongoing") null else "ongoing")
                        }
                    )
                }
            }
            item {
                Box(modifier = Modifier.testTag("library_status_completed")) {
                    XChip(
                        label = "Completed",
                        active = state.selectedStatus == "completed",
                        onClick = {
                            viewModel.selectStatus(if (state.selectedStatus == "completed") null else "completed")
                        }
                    )
                }
            }
        }

        if (state.genres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    XChip(
                        label = "All Genres",
                        active = state.selectedGenreId == null,
                        onClick = { viewModel.selectGenre(null) }
                    )
                }
                items(state.genres, key = { it.id }) { genre ->
                    XChip(
                        label = genre.name,
                        active = state.selectedGenreId == genre.id,
                        onClick = {
                            viewModel.selectGenre(if (state.selectedGenreId == genre.id) null else genre.id)
                        }
                    )
                }
            }
        }

        when {
            state.isInitialLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            state.errorMessage != null && state.animeList.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnifamErrorState(
                        message = state.errorMessage.orEmpty(),
                        onRetry = viewModel::loadInitialPage
                    )
                }
            }

            state.animeList.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnifamEmptyState(
                        title = stringResource(R.string.empty_catalog_title),
                        subtitle = stringResource(R.string.empty_catalog_subtitle),
                        actionLabel = "Refresh",
                        onActionClick = viewModel::loadInitialPage
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.animeList, key = { it.id }) { anime ->
                        XGridAnimeCard(anime = anime, onClick = { onAnimeClick(anime.id) })
                    }
                    if (state.hasMore) {
                        item(span = { GridItemSpan(columns) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Button(
                                    onClick = viewModel::loadMore,
                                    enabled = !state.isLoadingMore,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("library_load_more_button")
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(stringResource(R.string.load_more))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Genres tab (1.9.1, AnimeX theme): the theme's Genres design — a
 * plain headline, a chip row (All + one chip per genre) and an
 * adaptive poster grid of the catalog filtered by the selected chip.
 * Filtering rides [LibraryViewModel.selectGenre] over the loaded
 * pages; reaching the grid's end loads the next catalog page. (The
 * pre-theme genre-tile directory + TopAppBar is gone.)
 */
@Composable
fun GenresScreen(
    viewModel: LibraryViewModel,
    onAnimeClick: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Genres",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                XChip(
                    label = "All",
                    active = state.selectedGenreId == null,
                    onClick = { viewModel.selectGenre(null) }
                )
            }
            items(state.genres, key = { it.id }) { genre ->
                XChip(
                    label = genre.name,
                    active = state.selectedGenreId == genre.id,
                    onClick = {
                        viewModel.selectGenre(
                            if (state.selectedGenreId == genre.id) null else genre.id
                        )
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        when {
            state.isInitialLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            state.errorMessage != null && state.animeList.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamErrorState(
                        message = state.errorMessage.orEmpty(),
                        onRetry = viewModel::loadInitialPage
                    )
                }
            }

            state.animeList.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamEmptyState(
                        title = if (state.selectedGenreId == null) {
                            "No anime yet"
                        } else {
                            "No anime in this genre yet"
                        },
                        subtitle = if (state.selectedGenreId == null) {
                            "The catalog is empty right now — please check back soon."
                        } else {
                            "Nothing in the loaded catalog matches this genre yet."
                        },
                        actionLabel = if (state.hasMore) "Load more" else "Refresh",
                        onActionClick = if (state.hasMore) {
                            viewModel::loadMore
                        } else {
                            viewModel::loadInitialPage
                        }
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.animeList, key = { it.id }) { anime ->
                        XGridAnimeCard(anime = anime, onClick = { onAnimeClick(anime.id) })
                    }
                    if (state.hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LaunchedEffect(state.animeList.size, state.selectedGenreId) {
                                viewModel.loadMore()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = KairoxAccent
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

@Composable
fun TrendingScreen(
    viewModel: LibraryViewModel,
    widthSizeClass: WindowWidthSizeClass,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val trendingList = state.animeList.filter { it.trending }
        .ifEmpty { state.animeList.sortedByDescending { it.popularityScore } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Trending Anime", onBack = onBack)
        if (state.isInitialLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KairoxAccent)
            }
        } else if (trendingList.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnifamEmptyState(
                    title = "No Trending Anime Yet",
                    subtitle = "Trending anime from KaiRox will appear here.",
                    actionLabel = "Refresh",
                    onActionClick = viewModel::loadInitialPage
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(trendingList.withIndex().toList(), key = { it.value.id }) { (index, anime) ->
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        Box(modifier = Modifier.width(104.dp)) {
                            XGridAnimeCard(anime = anime, onClick = { onAnimeClick(anime.id) })
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 28.dp)
                        ) {
                            if (anime.genreNames.isNotEmpty()) {
                                Text(
                                    text = anime.genreNames.take(3).joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (anime.episodeCount > 0L) {
                                Text(
                                    text = "${anime.episodeCount} episodes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LatestReleasesScreen(
    viewModel: LibraryViewModel,
    onPlayEpisode: (animeId: String, episodeId: String) -> Unit,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val episodesState by viewModel.latestEpisodesState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        XScreenHeader(title = "Latest Releases", onBack = onBack)
        when (val current = episodesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnifamErrorState(message = current.message, onRetry = viewModel::loadInitialPage)
                }
            }
            is UiState.Success -> {
                val episodes = current.data
                if (episodes.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnifamEmptyState(
                            title = "No Episodes Published Yet",
                            subtitle = "New episodes published through the KaiRox Admin Dashboard appear here automatically."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(episodes, key = { it.id }) { ep: Episode ->
                            LatestReleaseRow(
                                episode = ep,
                                onPlay = { onPlayEpisode(ep.animeId, ep.id) },
                                onOpenSeries = { onAnimeClick(ep.animeId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestReleaseRow(
    episode: Episode,
    onPlay: () -> Unit,
    onOpenSeries: () -> Unit
) {
    val (gradA, gradB) = xGradientFor(episode.animeTitle.ifBlank { episode.animeId })
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .testTag("latest_release_row_${episode.id}"),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(gradA, gradB)))
            ) {
                if (episode.thumbnailUrl.isNotBlank()) {
                    AnifamAsyncImage(
                        url = episode.thumbnailUrl,
                        contentDescription = episode.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                    XSmallBadge(text = "EP ${episode.episodeNumber}")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.animeTitle.ifBlank { "KaiRox" },
                    style = MaterialTheme.typography.labelMedium,
                    color = KairoxAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Season ${episode.seasonNumber} • Episode ${episode.episodeNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "View Series →",
                    style = MaterialTheme.typography.labelLarge,
                    color = KairoxAccent,
                    modifier = Modifier
                        .clickable { onOpenSeries() }
                        .padding(vertical = 4.dp)
                )
            }
        }
    }
}
