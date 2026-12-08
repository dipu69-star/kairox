package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.AppSettings
import com.example.data.model.Episode
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.XAnimeCard
import com.example.ui.components.XBackdropArt
import com.example.ui.components.XChip
import com.example.ui.components.XEmptyState
import com.example.ui.components.XSectionHeader
import com.example.ui.components.XSkeletonRow
import com.example.ui.components.XSmallBadge
import com.example.ui.components.xGradientFor
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.HomeData
import com.example.ui.viewmodel.HomeViewModel
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Home (1.9.0, AnimeX theme): top bar with the KaiRox wordmark, an
 * AnimeX-style featured hero pager, Continue Watching with progress
 * bars, a Trending rail with giant numerals, then the remaining
 * catalog rails (Popular, Recently Added, Latest Episodes,
 * Recommended, Top Rated, Top 10, Upcoming, genre chips + per-genre
 * rails, Editor's Picks). Every rail is driven by HomeViewModel's
 * real Firestore data; rails with no data are not rendered.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTrending: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    notificationUnread: Int = 0,
    isSignedIn: Boolean = false,
    onOpenLatestReleases: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenreFilter: (String) -> Unit,
    onOpenContinueWatching: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userMessage) {
        val msg = userMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val current = state) {
            is UiState.Loading -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(3) {
                        Column {
                            XSectionHeader(title = "Loading…")
                            XSkeletonRow()
                        }
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnifamErrorState(
                        message = current.message,
                        onRetry = viewModel::refresh
                    )
                }
            }

            is UiState.Success -> {
                val settings = current.data.appSettings
                if (settings?.maintenanceMode == true) {
                    MaintenanceScreen(
                        message = settings.maintenanceMessage.ifBlank {
                            "KaiRox is temporarily unavailable while we fix a few things. Please check back soon."
                        },
                        onRetry = viewModel::refresh
                    )
                } else {
                    HomeContent(
                        data = current.data,
                        onAnimeClick = onAnimeClick,
                        onPlayEpisode = onPlayEpisode,
                        onOpenSearch = onOpenSearch,
                        onOpenDownloads = onOpenDownloads,
                        onOpenTrending = onOpenTrending,
                        onOpenNotifications = onOpenNotifications,
                        notificationUnread = notificationUnread,
                        onOpenLatestReleases = onOpenLatestReleases,
                        onOpenGenres = onOpenGenres,
                        onOpenGenreFilter = onOpenGenreFilter,
                        onOpenContinueWatching = onOpenContinueWatching,
                        onOpenSchedule = onOpenSchedule,
                        onToggleMyList = viewModel::toggleHeroMyList
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )
    }
}

@Composable
private fun KaiRoxTopBar(
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    notificationUnread: Int,
    onOpenSchedule: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Kai",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Rox",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = KairoxAccent
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onOpenSearch) {
            Icon(Icons.Filled.Search, contentDescription = "Search")
        }
        IconButton(onClick = onOpenSchedule) {
            Icon(Icons.Filled.DateRange, contentDescription = "Schedule")
        }
        IconButton(onClick = onOpenDownloads) {
            Icon(Icons.Filled.Download, contentDescription = "Downloads")
        }
        IconButton(onClick = onOpenNotifications) {
            BadgedBox(
                badge = {
                    if (notificationUnread > 0) {
                        Badge(containerColor = KairoxAccent) {
                            Text(if (notificationUnread > 9) "9+" else notificationUnread.toString())
                        }
                    }
                }
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
            }
        }
    }
}

@Composable
private fun HomeContent(
    data: HomeData,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTrending: () -> Unit,
    onOpenNotifications: () -> Unit,
    notificationUnread: Int,
    onOpenLatestReleases: () -> Unit,
    onOpenGenres: () -> Unit,
    onOpenGenreFilter: (String) -> Unit,
    onOpenContinueWatching: () -> Unit,
    onOpenSchedule: () -> Unit,
    onToggleMyList: (Anime) -> Unit
) {
    val catalogEmpty = data.featuredAnime.isEmpty() && data.trendingAnime.isEmpty() &&
        data.popularAnime.isEmpty() && data.recentlyAddedAnime.isEmpty()
    // AnimeX trending rail: the trending list, falling back to the
    // Top 10 list when nothing is flagged trending.
    val trendingList = data.trendingAnime.ifEmpty { data.top10Anime }
    val trendingIsFallback = data.trendingAnime.isEmpty() && data.top10Anime.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            KaiRoxTopBar(
                onOpenSearch = onOpenSearch,
                onOpenDownloads = onOpenDownloads,
                onOpenNotifications = onOpenNotifications,
                notificationUnread = notificationUnread,
                onOpenSchedule = onOpenSchedule
            )
        }

        if (data.appSettings?.bannerActive == true &&
            !data.appSettings?.announcement.isNullOrBlank()
        ) {
            item { AnnouncementBanner(settings = data.appSettings!!) }
        }

        if (data.featuredAnime.isNotEmpty()) {
            item {
                FeaturedHero(
                    featured = data.featuredAnime,
                    playTargets = data.featuredPlayTargets,
                    myListAnimeIds = data.myListAnimeIds,
                    onAnimeClick = onAnimeClick,
                    onPlayEpisode = onPlayEpisode,
                    onToggleMyList = onToggleMyList
                )
            }
        }

        if (catalogEmpty) {
            item {
                XEmptyState(
                    title = "No anime yet",
                    subtitle = "The catalog is empty right now. New titles are added from the admin panel — please check back soon."
                )
            }
        }

        if (data.continueWatching.isNotEmpty()) {
            item {
                Column {
                    XSectionHeader(
                        title = "Continue Watching",
                        action = "See all",
                        onAction = onOpenContinueWatching
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.continueWatching, key = { it.id }) { entry ->
                            ContinueWatchingCard(
                                entry = entry,
                                onClick = {
                                    onPlayEpisode(entry.animeId, entry.episodeId, entry.positionMs)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (trendingList.isNotEmpty()) {
            item {
                Column {
                    XSectionHeader(
                        title = "Trending Now",
                        action = "See all",
                        onAction = onOpenTrending
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(trendingList.take(10).withIndex().toList(), key = { it.value.id }) { (index, anime) ->
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                XAnimeCard(
                                    anime = anime,
                                    onClick = { onAnimeClick(anime.id) },
                                    width = 104
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (data.popularAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Most Popular",
                    items = data.popularAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }

        if (data.recentlyAddedAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Recently Added",
                    items = data.recentlyAddedAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }

        if (data.latestEpisodes.isNotEmpty()) {
            item {
                Column {
                    XSectionHeader(
                        title = "Latest Episodes",
                        action = "See all",
                        onAction = onOpenLatestReleases
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.latestEpisodes, key = { it.id }) { episode ->
                            LatestEpisodeCard(
                                episode = episode,
                                onClick = { onPlayEpisode(episode.animeId, episode.id, -1L) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (data.recommendedAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Recommended For You",
                    items = data.recommendedAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }

        if (data.topRatedAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Top Rated",
                    items = data.topRatedAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }

        if (data.top10Anime.isNotEmpty() && !trendingIsFallback) {
            item {
                Column {
                    XSectionHeader(
                        title = "Top 10 This Week",
                        action = "See all",
                        onAction = onOpenTrending
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(data.top10Anime.withIndex().toList(), key = { it.value.id }) { (index, anime) ->
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                XAnimeCard(
                                    anime = anime,
                                    onClick = { onAnimeClick(anime.id) },
                                    width = 104
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (data.upcomingAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Upcoming",
                    items = data.upcomingAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }

        if (data.genres.isNotEmpty()) {
            item {
                Column {
                    XSectionHeader(
                        title = "Genres",
                        action = "See all",
                        onAction = onOpenGenres
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(data.genres, key = { it.id }) { genre ->
                            XChip(
                                label = genre.name,
                                active = false,
                                onClick = { onOpenGenreFilter(genre.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        item {
            ScheduleEntry(onClick = onOpenSchedule)
        }

        data.genreSections.forEach { (genre, anime) ->
            item {
                Column {
                    XSectionHeader(
                        title = genre.name,
                        action = "Explore",
                        onAction = { onOpenGenreFilter(genre.id) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(anime, key = { it.id }) { item ->
                            XAnimeCard(
                                anime = item,
                                onClick = { onAnimeClick(item.id) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        if (data.featuredAnime.isNotEmpty()) {
            item {
                XAnimeRail(
                    title = "Editor's Picks",
                    items = data.featuredAnime,
                    onOpen = { onAnimeClick(it.id) }
                )
            }
        }
    }
}

@Composable
private fun XAnimeRail(title: String, items: List<Anime>, onOpen: (Anime) -> Unit) {
    // Local wrapper so the section spacing matches the AnimeX home feed.
    com.example.ui.components.XAnimeRail(title = title, items = items, onOpen = onOpen)
}

@Composable
private fun ScheduleEntry(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = KairoxAccent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Airing Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "See what's airing this week",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Open",
                style = MaterialTheme.typography.labelLarge,
                color = KairoxAccent
            )
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
}

@Composable
private fun ContinueWatchingCard(entry: WatchHistoryEntry, onClick: () -> Unit) {
    val progress = when {
        entry.progressPercent > 0L -> (entry.progressPercent / 100f).coerceIn(0f, 1f)
        entry.durationMs > 0L -> (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val (gradA, gradB) = xGradientFor(entry.animeTitle.ifBlank { entry.animeId })
    Column(
        modifier = Modifier
            .width(210.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(gradA, gradB)))
        ) {
            val thumb = entry.thumbnailUrl.ifBlank { entry.posterUrl }
            if (thumb.isNotBlank()) {
                AnifamAsyncImage(
                    url = thumb,
                    contentDescription = entry.animeTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = entry.animeTitle,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Episode ${entry.episodeNumber} · ${(progress * 100).toInt()}% watched",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LatestEpisodeCard(episode: Episode, onClick: () -> Unit) {
    val (gradA, gradB) = xGradientFor(episode.animeTitle.ifBlank { episode.animeId })
    Column(
        modifier = Modifier
            .width(170.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = episode.animeTitle.ifBlank { episode.title },
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append("Episode ${episode.episodeNumber}")
                if (episode.audioType.isNotBlank()) {
                    append(" · ${episode.audioType.uppercase(Locale.US)}")
                }
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * AnimeX-style featured hero: a 16:10 backdrop pager with a dark
 * bottom gradient, a FEATURED label, title, genre/rating line, and
 * Play / My List actions; pager dots sit centred under the pager.
 * Tapping the backdrop opens the title's Details.
 */
@Composable
private fun FeaturedHero(
    featured: List<Anime>,
    playTargets: Map<String, Episode>,
    myListAnimeIds: Set<String>,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onToggleMyList: (Anime) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { featured.size })

    LaunchedEffect(featured.size) {
        if (featured.size > 1) {
            while (true) {
                delay(6_000)
                pagerState.animateScrollToPage(
                    (pagerState.currentPage + 1) % featured.size
                )
            }
        }
    }

    Column {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val anime = featured[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clickable { onAnimeClick(anime.id) }
            ) {
                XBackdropArt(anime, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "FEATURED",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = anime.title,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        if (anime.genreNames.isNotEmpty()) {
                            append(anime.genreNames.take(3).joinToString(" · "))
                        }
                        if (anime.rating > 0.0) {
                            if (isNotEmpty()) append("  ·  ")
                            append("★ ${anime.rating}")
                        }
                    }
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val target = playTargets[anime.id]
                        Button(
                            onClick = {
                                if (target != null) {
                                    onPlayEpisode(anime.id, target.id, -1L)
                                } else {
                                    onAnimeClick(anime.id)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoxAccent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play")
                        }
                        OutlinedButton(
                            onClick = { onToggleMyList(anime) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.35f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = if (anime.id in myListAnimeIds) {
                                    Icons.Filled.Check
                                } else {
                                    Icons.Filled.Add
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("My List", color = Color.White)
                        }
                    }
                }
            }
        }
        if (featured.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                featured.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (pagerState.currentPage == index) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun AnnouncementBanner(settings: AppSettings) {
    val text = settings.announcement.trim()
    if (text.isBlank()) return
    val context = LocalContext.current
    val warning = settings.bannerType.equals("warning", ignoreCase = true)
    val accent = if (warning) AnifamAmber else KairoxAccent
    val link = settings.bannerLink.trim()
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = "Announcement",
                tint = accent
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (settings.featuredBannerTitle.isNotBlank()) {
                    Text(
                        text = settings.featuredBannerTitle.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (link.isNotBlank() && settings.bannerLinkText.isNotBlank()) {
                    Text(
                        text = settings.bannerLinkText.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
            }
        }
    }
    if (link.isNotBlank()) {
        Surface(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(link))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
        ) { content() }
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
        ) { content() }
    }
    Spacer(modifier = Modifier.height(6.dp))
}

@Composable
private fun MaintenanceScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Maintenance",
                tint = AnifamAmber,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "Under maintenance",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            OutlinedButton(onClick = onRetry) {
                Text("Try again")
            }
        }
    }
}
