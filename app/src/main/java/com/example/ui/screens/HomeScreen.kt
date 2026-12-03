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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Anime
import com.example.data.model.AppSettings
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
import com.example.ui.components.RankedPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerLoadingRow
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxRed
import com.example.ui.viewmodel.HomeData
import com.example.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.delay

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

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HomeTopBar(
            onOpenSearch = onOpenSearch,
            onOpenSchedule = onOpenSchedule,
            onOpenDownloads = onOpenDownloads,
            onOpenNotifications = onOpenNotifications,
            notificationUnread = notificationUnread,
            isSignedIn = isSignedIn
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
                                .clip(RoundedCornerShape(18.dp))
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
                val settings = current.data.appSettings
                if (settings?.maintenanceMode == true) {
                    // Maintenance gate (1.4.5): the panel's maintenance mode
                    // replaces the whole Home content with the admin's
                    // message until it is switched off again.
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
                        onOpenTrending = onOpenTrending,
                        onOpenLatestReleases = onOpenLatestReleases,
                        onOpenGenres = onOpenGenres,
                        onOpenGenreFilter = onOpenGenreFilter,
                        onOpenContinueWatching = onOpenContinueWatching,
                        onRefresh = viewModel::refresh,
                        onToggleMyList = viewModel::toggleHeroMyList
                    )
                }
            }
        }
    }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )
    }
}

@Composable
private fun HomeTopBar(
    onOpenSearch: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    notificationUnread: Int = 0,
    isSignedIn: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AnifamLogoBadge(showSubtitle = false)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                onClick = onOpenSchedule,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_schedule_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "Weekly schedule",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onOpenDownloads,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_downloads_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Downloads",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            // Notifications bell (1.4.4): signed-in users only — guests
            // have no inbox and never see it. The badge is the real
            // unread count from the notifications listener.
            if (isSignedIn) {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (notificationUnread > 0) {
                                Badge(containerColor = KairoxRed) {
                                    Text(
                                        text = if (notificationUnread > 99) {
                                            "99+"
                                        } else {
                                            notificationUnread.toString()
                                        },
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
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
    onRefresh: () -> Unit,
    onToggleMyList: (Anime) -> Unit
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
            if (data.appSettings?.bannerActive == true && !data.appSettings?.announcement.isNullOrBlank()) {
                item {
                    AnnouncementBanner(settings = data.appSettings!!)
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
        if (data.appSettings?.bannerActive == true && !data.appSettings?.announcement.isNullOrBlank()) {
            item {
                AnnouncementBanner(settings = data.appSettings!!)
            }
        }

        if (data.featuredAnime.isNotEmpty()) {
            item {
                FeaturedHeroBanner(
                    featured = data.featuredAnime,
                    playTargets = data.featuredPlayTargets,
                    myListAnimeIds = data.myListAnimeIds,
                    onAnimeClick = onAnimeClick,
                    onPlayEpisode = { anime, episode ->
                        onPlayEpisode(anime.id, episode.id, -1L)
                    },
                    onToggleMyList = onToggleMyList
                )
            }
        }

        if (data.continueWatching.isNotEmpty()) {
            item {
                ContinueWatchingSection(
                    items = data.continueWatching,
                    animeTypes = data.continueWatchingTypes,
                    onPlayEpisode = onPlayEpisode,
                    onSeeAll = onOpenContinueWatching
                )
            }
        }

        if (data.trendingAnime.isNotEmpty()) {
            item {
                RankedPosterRail(
                    title = "Trending",
                    animeList = data.trendingAnime,
                    onAnimeClick = onAnimeClick,
                    actionLabel = "See all",
                    onActionClick = onOpenTrending
                )
            }
        }

        if (data.top10Anime.isNotEmpty()) {
            item {
                RankedPosterRail(
                    title = "Top 10",
                    animeList = data.top10Anime,
                    onAnimeClick = onAnimeClick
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

/**
 * Home announcement banner (1.4.5), driven by appSettings/mobile fields the
 * admin panel's ঘোষণা / Banner section writes. Shows only when the panel
 * has bannerActive = true (HomeContent enforces that plus a non-blank
 * announcement). "info" uses the red accent; "warning" uses amber. When
 * bannerLink is set the whole banner is tappable and opens the link.
 */
@Composable
private fun AnnouncementBanner(settings: AppSettings) {
    val text = settings.announcement.trim()
    if (text.isBlank()) return
    val context = LocalContext.current
    val warning = settings.bannerType.equals("warning", ignoreCase = true)
    val accent = if (warning) AnifamAmber else KairoxRed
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
}

/**
 * Full-screen maintenance state (1.4.5): shown instead of the Home content
 * while the panel's maintenanceMode is on. [message] is the admin's text
 * (HomeScreen substitutes a default when the panel left it blank).
 */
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

@Composable
private fun FeaturedHeroBanner(
    featured: List<Anime>,
    playTargets: Map<String, Episode>,
    myListAnimeIds: Set<String>,
    onAnimeClick: (String) -> Unit,
    onPlayEpisode: (Anime, Episode) -> Unit,
    onToggleMyList: (Anime) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { featured.size })

    // Auto-scroll the hero every 5 s (Netflix-style slider, 1.5.0); the
    // pager still accepts manual swipes and wraps back to the first item.
    LaunchedEffect(featured.size) {
        if (featured.size > 1) {
            while (true) {
                delay(5_000)
                pagerState.animateScrollToPage(
                    (pagerState.currentPage + 1) % featured.size
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { index ->
            val anime = featured[index]
            val target = playTargets[anime.id]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .clickable { onAnimeClick(anime.id) }
                    .testTag("featured_banner_${anime.id}")
            ) {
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
                                    Color(0x100B0B0F),
                                    Color(0x550B0B0F),
                                    Color(0xF20B0B0F)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                ) {
                    Text(
                        text = anime.title,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Meta row (1.5.0): gold rating, year, episode count —
                    // every value comes from the real catalog doc.
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (anime.rating > 0.0) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AnifamAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", anime.rating),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        if (anime.releaseYear > 0) {
                            Text(
                                text = anime.releaseYear.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB3B3B3)
                            )
                        }
                        if (anime.episodeCount > 0L) {
                            Text(
                                text = "${anime.episodeCount} Episodes",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB3B3B3)
                            )
                        }
                    }
                    if (anime.genreNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = anime.genreNames.take(3).joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB3B3B3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (target != null) onPlayEpisode(anime, target)
                                else onAnimeClick(anime.id)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KairoxRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("featured_play_button_${anime.id}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onAnimeClick(anime.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2A2A35).copy(alpha = 0.85f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("featured_more_info_button_${anime.id}")
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("More Info")
                        }
                        val inList = anime.id in myListAnimeIds
                        Surface(
                            onClick = { onToggleMyList(anime) },
                            shape = CircleShape,
                            color = Color(0xFF2A2A35).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("featured_my_list_button_${anime.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (inList) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = if (inList) "In My List" else "Add to My List",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (featured.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 24.dp),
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
                                if (selected) KairoxRed
                                else Color.White.copy(alpha = 0.4f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedPosterRail(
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
            itemsIndexed(animeList.take(10), key = { _, anime -> anime.id }) { index, anime ->
                RankedPosterCard(
                    rank = index + 1,
                    anime = anime,
                    onClick = { onAnimeClick(anime.id) }
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingSection(
    items: List<WatchHistoryEntry>,
    animeTypes: Map<String, String>,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onSeeAll: () -> Unit
) {
    Column {
        SectionHeader(
            title = "Continue Watching",
            actionLabel = "See all",
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.episodeId }) { entry ->
                ContinueWatchingCard(
                    entry = entry,
                    animeType = animeTypes[entry.animeId].orEmpty(),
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
