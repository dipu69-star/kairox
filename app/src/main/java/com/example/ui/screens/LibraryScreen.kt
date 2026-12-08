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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.XChip
import com.example.ui.components.XPosterArt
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
            Column {
                Text(
                    text = "Anime Library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Browse published series & movies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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

/** Parses a panel-provided hex colour ("#RRGGBB" / "RRGGBB" / "#AARRGGBB"); null when unusable. */
private fun parseGenreAccentColor(raw: String): Color? {
    val hex = raw.trim().removePrefix("#")
    if (hex.length != 6 && hex.length != 8) return null
    val value = hex.toLongOrNull(16) ?: return null
    return if (hex.length == 6) Color(0xFF000000L or value) else Color(value)
}

private val genreFallbackPalette = listOf(
    Color(0xFF0E7490), Color(0xFF6D28D9), Color(0xFF9D2449), Color(0xFF166534),
    Color(0xFF9A3412), Color(0xFF1D4ED8), Color(0xFF7C2D12), Color(0xFF155E75)
)

private fun genreFallbackColor(genre: Genre): Color =
    parseGenreAccentColor(genre.accentColor)
        ?: genreFallbackPalette[(genre.name.hashCode().mod(genreFallbackPalette.size) + genreFallbackPalette.size) % genreFallbackPalette.size]

@Composable
private fun GenreCard(
    genre: Genre,
    onClick: () -> Unit
) {
    val (gradA, gradB) = xGradientFor(genre.name.ifBlank { genre.id })
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("genre_card_${genre.id}"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(gradA, gradB)))
            )
            if (genre.imageUrl.isNotBlank()) {
                AnifamAsyncImage(
                    url = genre.imageUrl,
                    contentDescription = "${genre.name} artwork",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = genre.name.trim().firstOrNull()?.uppercase() ?: "",
                    fontSize = 120.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp)
                )
            }
            // Bottom scrim so the name stays readable over artwork.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC0B0B0E))
                        )
                    )
            )
            Text(
                text = genre.name,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenresScreen(
    viewModel: LibraryViewModel,
    widthSizeClass: WindowWidthSizeClass,
    onGenreClick: (String) -> Unit,
    onBack: () -> Unit,
    showBackButton: Boolean = true
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val columns = when (widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 4
        WindowWidthSizeClass.Medium -> 3
        else -> 2
    }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val visibleGenres = remember(state.genres, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) state.genres
        else state.genres.filter { it.name.contains(q, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Genres") },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("genres_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (searchVisible) "Close genre search" else "Search genres"
                        )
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
            if (searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter genres by name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("genres_search_field")
                )
            }
            when {
                state.genres.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnifamEmptyState(
                            title = "No Active Genres",
                            subtitle = "Genres configured in the KaiRox Admin Dashboard will appear here.",
                            actionLabel = "Refresh",
                            onActionClick = viewModel::loadInitialPage
                        )
                    }
                }

                visibleGenres.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnifamEmptyState(
                            title = "No Matching Genres",
                            subtitle = "No genre name matches \"$searchQuery\"."
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(visibleGenres, key = { it.id }) { genre ->
                            GenreCard(genre = genre, onClick = { onGenreClick(genre.id) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Whatshot, contentDescription = null, tint = KairoxAccent)
                        Text("Trending Anime")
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
        if (state.isInitialLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = KairoxAccent)
            }
        } else if (trendingList.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LatestReleasesScreen(
    viewModel: LibraryViewModel,
    onPlayEpisode: (animeId: String, episodeId: String) -> Unit,
    onAnimeClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val episodesState by viewModel.latestEpisodesState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Latest Releases") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        when (val current = episodesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    AnifamErrorState(message = current.message, onRetry = viewModel::loadInitialPage)
                }
            }
            is UiState.Success -> {
                val episodes = current.data
                if (episodes.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        AnifamEmptyState(
                            title = "No Episodes Published Yet",
                            subtitle = "New episodes published through the KaiRox Admin Dashboard appear here automatically."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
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
