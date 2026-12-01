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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.AnifamLogoBadge
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.EpisodeRailCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerLoadingRow
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.AnifamCyan
import com.example.ui.theme.AnifamViolet
import com.example.ui.viewmodel.HomeData
import com.example.ui.viewmodel.HomeViewModel
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenTrending: () -> Unit,
    onOpenLatestReleases: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenreFilter: (String) -> Unit,
    onOpenContinueWatching: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HomeTopBar(
            onOpenSearch = onOpenSearch,
            onOpenProfile = onOpenProfile,
            onRefresh = viewModel::refresh
        )

        when (val current = state) {
            is UiState.Loading -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(260.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                    items(3) {
                        ShimmerLoadingRow()
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AnifamErrorState(
                        message = current.message,
                        onRetry = viewModel::refresh
                    )
                }
            }

            is UiState.Success -> {
                HomeContent(
                    data = current.data,
                    onAnimeClick = onAnimeClick,
                    onPlayEpisode = onPlayEpisode,
                    onOpenTrending = onOpenTrending,
                    onOpenLatestReleases = onOpenLatestReleases,
                    onOpenGenres = onOpenGenres,
                    onOpenGenreFilter = onOpenGenreFilter,
                    onOpenContinueWatching = onOpenContinueWatching,
                    onRefresh = viewModel::refresh
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AnifamLogoBadge(showSubtitle = true)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh catalog",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search anime",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onOpenProfile,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_profile_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "User profile",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    data: HomeData,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenTrending: () -> Unit,
    onOpenLatestReleases: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenreFilter: (String) -> Unit,
    onOpenContinueWatching: () -> Unit,
    onRefresh: () -> Unit
) {
    val hasNoCatalog = data.featuredAnime.isEmpty() &&
        data.trendingAnime.isEmpty() &&
        data.latestEpisodes.isEmpty() &&
        data.recentlyAddedAnime.isEmpty()

    if (hasNoCatalog) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            if (data.appSettings?.maintenanceMode == true || !data.appSettings?.announcement.isNullOrBlank()) {
                item {
                    AnnouncementBanner(
                        text = data.appSettings?.maintenanceMessage?.ifBlank {
                            data.appSettings.announcement
                        } ?: data.appSettings?.announcement.orEmpty()
                    )
                }
            }
            item {
                AnifamEmptyState(
                    title = stringResource(R.string.empty_catalog_title),
                    subtitle = stringResource(R.string.empty_catalog_subtitle),
                    actionLabel = "Refresh Catalog",
                    onActionClick = onRefresh
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (data.appSettings?.maintenanceMode == true || !data.appSettings?.announcement.isNullOrBlank()) {
            item {
                AnnouncementBanner(
                    text = data.appSettings?.maintenanceMessage?.ifBlank {
                        data.appSettings.announcement
                    } ?: data.appSettings?.announcement.orEmpty()
                )
            }
        }

        if (data.featuredAnime.isNotEmpty()) {
            item {
                FeaturedHeroBanner(
                    featured = data.featuredAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.continueWatching.isNotEmpty()) {
            item {
                ContinueWatchingSection(
                    items = data.continueWatching,
                    onPlayEpisode = onPlayEpisode,
                    onSeeAll = onOpenContinueWatching
                )
            }
        }

        if (data.trendingAnime.isNotEmpty()) {
            item {
                AnimePosterRail(
                    title = "Trending Now",
                    animeList = data.trendingAnime,
                    onAnimeClick = onAnimeClick,
                    actionLabel = "See All",
                    onActionClick = onOpenTrending
                )
            }
        }

        if (data.latestEpisodes.isNotEmpty()) {
            item {
                LatestEpisodesRail(
                    episodes = data.latestEpisodes,
                    onEpisodeClick = { ep -> onPlayEpisode(ep.animeId, ep.id, -1L) },
                    onSeeAll = onOpenLatestReleases
                )
            }
        }

        if (data.popularAnime.isNotEmpty()) {
            item {
                AnimePosterRail(
                    title = "Popular on KaiRox",
                    animeList = data.popularAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.recentlyAddedAnime.isNotEmpty()) {
            item {
                AnimePosterRail(
                    title = "Recently Added",
                    animeList = data.recentlyAddedAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.genres.isNotEmpty()) {
            item {
                GenresStrip(
                    genres = data.genres,
                    onGenreClick = onOpenGenreFilter,
                    onSeeAll = onOpenGenres
                )
            }
        }

        data.genreSections.forEach { (genre, list) ->
            item(key = "genre_section_${genre.id}") {
                AnimePosterRail(
                    title = genre.name,
                    animeList = list,
                    onAnimeClick = onAnimeClick,
                    actionLabel = "Explore",
                    onActionClick = { onOpenGenreFilter(genre.id) }
                )
            }
        }
    }
}

@Composable
private fun AnnouncementBanner(text: String) {
    if (text.isBlank()) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AnifamViolet.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = "Announcement",
                tint = AnifamCyan
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    featured: List<Anime>,
    onAnimeClick: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { featured.size })

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { index ->
            val anime = featured[index]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onAnimeClick(anime.id) }
                    .testTag("featured_banner_${anime.id}"),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnifamAsyncImage(
                        url = anime.bannerUrl.ifBlank { anime.posterUrl },
                        contentDescription = "${anime.title} banner",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x22070B14),
                                        Color(0x88070B14),
                                        Color(0xF2070B14)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = AnifamCyan,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "FEATURED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF04131B),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (anime.rating > 0.0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = AnifamAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f", anime.rating),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            if (anime.genreNames.isNotEmpty()) {
                                Text(
                                    text = anime.genreNames.take(2).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD0D9EE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = anime.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (anime.synopsis.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = anime.synopsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFBFCBE3),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onAnimeClick(anime.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AnifamCyan,
                                    contentColor = Color(0xFF04131B)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("featured_watch_button_${anime.id}")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Watch Now")
                            }
                            OutlinedButton(
                                onClick = { onAnimeClick(anime.id) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("featured_details_button_${anime.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Details", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (featured.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(featured.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (selected) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) AnifamCyan
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<WatchHistoryEntry>,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onSeeAll: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Continue Watching",
            actionLabel = "See All",
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.episodeId }) { entry ->
                ContinueWatchingCard(
                    entry = entry,
                    onClick = { onPlayEpisode(entry.animeId, entry.episodeId, entry.positionMs) }
                )
            }
        }
    }
}

@Composable
private fun AnimePosterRail(
    title: String,
    animeList: List<Anime>,
    onAnimeClick: (String) -> Unit,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column {
        SectionHeader(
            title = title,
            actionLabel = actionLabel,
            onActionClick = onActionClick
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(animeList, key = { it.id }) { anime ->
                AnimePosterCard(
                    anime = anime,
                    onClick = { onAnimeClick(anime.id) },
                    modifier = Modifier.width(142.dp)
                )
            }
        }
    }
}

@Composable
private fun LatestEpisodesRail(
    episodes: List<Episode>,
    onEpisodeClick: (Episode) -> Unit,
    onSeeAll: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Latest Episodes",
            actionLabel = "See All",
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(episodes, key = { it.id }) { ep ->
                EpisodeRailCard(
                    episode = ep,
                    onClick = { onEpisodeClick(ep) }
                )
            }
        }
    }
}

@Composable
private fun GenresStrip(
    genres: List<Genre>,
    onGenreClick: (String) -> Unit,
    onSeeAll: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Browse Genres",
            actionLabel = "All Genres",
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(genres, key = { it.id }) { genre ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onGenreClick(genre.id) }
                        .minimumInteractiveComponentSize()
                        .testTag("home_genre_chip_${genre.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, AnifamViolet.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = genre.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
