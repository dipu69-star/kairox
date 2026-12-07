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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.AppSettings
import com.example.data.model.Episode
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.KaiRoxContinueCard
import com.example.ui.components.KaiRoxEpisodeCard
import com.example.ui.components.KaiRoxPosterCard
import com.example.ui.components.KaiRoxRankedCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShimmerLoadingRow
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.HomeData
import com.example.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.delay

/**
 * Home (1.8.0, Phase 1 of the AniFam 0.2.18 parity rebuild): the
 * brand top bar now floats over an edge-to-edge featured hero, and
 * the rails follow AniFam's composition — hero, Continue Watching,
 * Trending with rank numerals, then KaiRox's remaining rails
 * (Popular, Recently Added, Latest Episodes, Recommended, Top Rated,
 * Top 10, Upcoming, Popular Genres, per-genre rails, Editor's Picks).
 * Clean by design (Md's direction): the hero carries only backdrop,
 * title, genre line, Play / + My List and pager dots — no chips or
 * badge clutter. Every rail is driven by HomeViewModel's real
 * Firestore data; rails with no data are not rendered.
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

    val heroPresent = (state as? UiState.Success)?.let { success ->
        success.data.featuredAnime.isNotEmpty() &&
            success.data.appSettings?.maintenanceMode != true
    } ?: false

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val current = state) {
            is UiState.Loading -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 84.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(280.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                    items(3) { ShimmerLoadingRow() }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 64.dp),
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
                    Box(modifier = Modifier.padding(top = 64.dp)) {
                        MaintenanceScreen(
                            message = settings.maintenanceMessage.ifBlank {
                                "KaiRox is temporarily unavailable while we fix a few things. Please check back soon."
                            },
                            onRetry = viewModel::refresh
                        )
                    }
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
                        onToggleMyList = viewModel::toggleHeroMyList
                    )
                }
            }
        }

        KaiRoxTopBar(
            onOpenSearch = onOpenSearch,
            onOpenSchedule = onOpenSchedule,
            onOpenDownloads = onOpenDownloads,
            onOpenNotifications = onOpenNotifications,
            notificationUnread = notificationUnread,
            showScrim = heroPresent,
            modifier = Modifier.align(Alignment.TopCenter)
        )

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
    onOpenSchedule: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    notificationUnread: Int,
    showScrim: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showScrim) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.background)
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "kai",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = if (showScrim) Color.White else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Rox",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = KairoxAccent
                )
            }
            val iconTint = if (showScrim) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onBackground
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = iconTint)
            }
            IconButton(onClick = onOpenSchedule) {
                Icon(Icons.Filled.DateRange, contentDescription = "Schedule", tint = iconTint)
            }
            IconButton(onClick = onOpenDownloads) {
                Icon(Icons.Filled.Download, contentDescription = "Downloads", tint = iconTint)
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
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = iconTint)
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
    onToggleMyList: (Anime) -> Unit
) {
    val catalogEmpty = data.featuredAnime.isEmpty() && data.trendingAnime.isEmpty() &&
        data.popularAnime.isEmpty() && data.recentlyAddedAnime.isEmpty()
    val bannerShows = data.appSettings?.bannerActive == true &&
        !data.appSettings?.announcement.isNullOrBlank()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // When the announcement banner leads (no hero above it), it
        // needs clearance for the overlaid top bar; the edge-to-edge
        // hero otherwise starts flush at the top of the screen.
        contentPadding = PaddingValues(
            top = if (bannerShows && data.featuredAnime.isEmpty()) 84.dp else 0.dp,
            bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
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
                AnifamEmptyState(
                    title = "No anime yet",
                    subtitle = "The catalog is empty right now. New titles are added from the admin panel — please check back soon."
                )
            }
        }

        // AniFam order: Continue Watching comes straight after the
        // hero, then Trending with its rank numerals.
        if (data.continueWatching.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Continue Watching",
                        actionLabel = "See all",
                        onActionClick = onOpenContinueWatching
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.continueWatching, key = { it.id }) { entry ->
                            KaiRoxContinueCard(
                                entry = entry,
                                animeType = data.continueWatchingTypes[entry.animeId] ?: "",
                                onClick = {
                                    onPlayEpisode(entry.animeId, entry.episodeId, entry.positionMs)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (data.trendingAnime.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Trending",
                        actionLabel = "See all",
                        onActionClick = onOpenTrending
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(data.trendingAnime.take(10).size) { index ->
                            val anime = data.trendingAnime[index]
                            KaiRoxRankedCard(
                                rank = index + 1,
                                anime = anime,
                                onClick = { onAnimeClick(anime.id) }
                            )
                        }
                    }
                }
            }
        }

        if (data.popularAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Popular Anime",
                    anime = data.popularAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.recentlyAddedAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Recently Added",
                    anime = data.recentlyAddedAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.latestEpisodes.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Latest Episodes",
                        actionLabel = "See all",
                        onActionClick = onOpenLatestReleases
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.latestEpisodes, key = { it.id }) { episode ->
                            KaiRoxEpisodeCard(
                                episode = episode,
                                onClick = { onPlayEpisode(episode.animeId, episode.id, -1L) }
                            )
                        }
                    }
                }
            }
        }

        if (data.recommendedAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Recommended For You",
                    anime = data.recommendedAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.topRatedAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Top Rated Anime",
                    anime = data.topRatedAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.top10Anime.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(title = "Top 10 This Week")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(data.top10Anime.size) { index ->
                            KaiRoxRankedCard(
                                rank = index + 1,
                                anime = data.top10Anime[index],
                                onClick = { onAnimeClick(data.top10Anime[index].id) }
                            )
                        }
                    }
                }
            }
        }

        if (data.upcomingAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Upcoming Anime",
                    anime = data.upcomingAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.genres.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Popular Genres",
                        actionLabel = "See all",
                        onActionClick = onOpenGenres
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(data.genres, key = { it.id }) { genre ->
                            GenreCard(
                                genre = genre,
                                onClick = { onOpenGenreFilter(genre.id) }
                            )
                        }
                    }
                }
            }
        }

        data.genreSections.forEach { (genre, anime) ->
            item {
                AnimeRail(
                    title = genre.name,
                    anime = anime,
                    actionLabel = "Explore",
                    onAction = { onOpenGenreFilter(genre.id) },
                    onAnimeClick = onAnimeClick
                )
            }
        }

        if (data.featuredAnime.isNotEmpty()) {
            item {
                AnimeRail(
                    title = "Editor's Picks",
                    anime = data.featuredAnime,
                    onAnimeClick = onAnimeClick
                )
            }
        }
    }
}

@Composable
private fun AnimeRail(
    title: String,
    anime: List<Anime>,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onAnimeClick: (String) -> Unit
) {
    Column {
        SectionHeader(title = title, actionLabel = actionLabel, onActionClick = onAction)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(anime, key = { it.id }) { item ->
                KaiRoxPosterCard(anime = item, onClick = { onAnimeClick(item.id) })
            }
        }
    }
}

@Composable
private fun GenreCard(genre: Genre, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(width = 148.dp, height = 84.dp)
    ) {
        Box {
            if (genre.imageUrl.isNotBlank()) {
                AnifamAsyncImage(
                    url = genre.imageUrl,
                    contentDescription = genre.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
            }
            Text(
                text = genre.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Edge-to-edge featured hero (1.8.0, AniFam composition): the
 * backdrop fills the width of the screen and runs under the status
 * bar and the floating top bar, fading into the page background at
 * the bottom. Content is deliberately AniFam-minimal: title, genre
 * line, a red Play button and an outlined + My List button, with
 * the pager dots at the bottom-right of the backdrop. Tapping the
 * backdrop opens the title's Details.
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

    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.84f)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val anime = featured[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onAnimeClick(anime.id) }
            ) {
                AnifamAsyncImage(
                    url = anime.bannerUrl.ifBlank { anime.posterUrl },
                    contentDescription = anime.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Black.copy(alpha = 0.35f),
                                    0.25f to Color.Transparent,
                                    0.55f to Color.Transparent,
                                    0.85f to background.copy(alpha = 0.6f),
                                    1f to background
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    Text(
                        text = anime.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (anime.genreNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = anime.genreNames.take(3).joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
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
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(featured.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 16.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) KairoxAccent
                                else Color.White.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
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
