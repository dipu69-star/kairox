package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.UiState
import com.example.data.model.WatchlistStatus
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamEmptyState
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.EpisodeDownloadButton
import com.example.ui.components.KaiRoxPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AnimeDetailViewModel
import java.util.Locale

/**
 * Anime details (1.7.0 rebuild, spec §4): banner header, poster + meta,
 * Watch Now / My List (all five library statuses) / Favorite / Share /
 * Episodes actions, synopsis, a facts grid (status, format, year,
 * episodes, rating, audio + subtitle availability from the episode
 * records), season selector with a searchable paginated episode list,
 * and related titles by shared genre. Rows with no underlying catalog
 * data (e.g. studio/director — not stored in the catalog) are omitted,
 * never invented.
 */
@Composable
fun AnimeDetailScreen(
    viewModel: AnimeDetailViewModel,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onOpenEpisodesScreen: (animeId: String, seasonId: String?) -> Unit,
    onBack: () -> Unit,
    onAnimeClick: ((animeId: String) -> Unit)? = null
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()
    val related by viewModel.relatedState.collectAsStateWithLifecycle()
    val localShelf by viewModel.localShelfStatus.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val episodeSearchQuery by viewModel.episodeSearchQuery.collectAsStateWithLifecycle()
    val episodeSearchResults by viewModel.episodeSearchResults.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = detailState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KairoxAccent)
                }
            }

            is UiState.Error -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    DetailBackBar(onBack = onBack)
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnifamEmptyState(
                            title = "Couldn't load this title",
                            subtitle = current.message
                        )
                    }
                }
            }

            is UiState.Success -> {
                val data = current.data
                val anime = data.anime
                val displayedEpisodes = episodeSearchResults ?: episodesState.episodes
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        DetailHeader(
                            anime = anime,
                            onBack = onBack
                        )
                    }
                    item {
                        DetailActions(
                            anime = anime,
                            watchlistStatus = data.watchlistStatus,
                            localShelf = localShelf,
                            isFavorite = data.isFavorite,
                            resumeEntry = data.latestWatchedEntry,
                            firstEpisode = episodesState.episodes.firstOrNull(),
                            onPlay = { episodeId, posMs ->
                                onPlayEpisode(anime.id, episodeId, posMs)
                            },
                            onSetStatus = { status -> viewModel.setWatchlistStatus(anime, status) },
                            onSetLocalShelf = { status -> viewModel.setLocalShelf(anime, status) },
                            onRemoveFromList = {
                                viewModel.clearLocalShelf()
                                viewModel.removeFromWatchlist(anime.id)
                            },
                            onToggleFavorite = {
                                viewModel.toggleFavorite(anime, data.isFavorite)
                            },
                            onOpenEpisodes = {
                                onOpenEpisodesScreen(anime.id, episodesState.selectedSeasonId)
                            }
                        )
                    }
                    if (anime.synopsis.isNotBlank()) {
                        item {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = "Synopsis",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                ExpandableSynopsis(text = anime.synopsis)
                            }
                        }
                    }
                    item {
                        FactsGrid(
                            anime = anime,
                            episodes = episodesState.episodes
                        )
                    }
                    item {
                        Column {
                            SectionHeader(
                                title = "Episodes",
                                actionLabel = "View all",
                                onActionClick = {
                                    onOpenEpisodesScreen(anime.id, episodesState.selectedSeasonId)
                                }
                            )
                            if (data.seasons.size > 1) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    items(data.seasons, key = { it.id }) { season ->
                                        FilterChip(
                                            selected = episodesState.selectedSeasonId == season.id,
                                            onClick = { viewModel.selectSeason(season.id) },
                                            label = {
                                                Text(
                                                    season.title.ifBlank {
                                                        "Season ${season.seasonNumber}"
                                                    }
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = KairoxAccent,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = episodeSearchQuery,
                                onValueChange = { viewModel.setEpisodeSearchQuery(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                placeholder = { Text("Search episodes by title or number") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = KairoxAccent,
                                    cursorColor = KairoxAccent
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            when {
                                episodesState.isLoading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = KairoxAccent)
                                    }
                                }

                                episodesState.errorMessage != null && displayedEpisodes.isEmpty() -> {
                                    AnifamErrorState(
                                        message = episodesState.errorMessage!!,
                                        onRetry = { viewModel.loadInitialEpisodes() }
                                    )
                                }

                                displayedEpisodes.isEmpty() -> {
                                    AnifamEmptyState(
                                        title = "No episodes yet",
                                        subtitle = if (episodeSearchQuery.isNotBlank()) {
                                            "No episode matches your search in this season."
                                        } else {
                                            "Episodes for this title haven't been added yet. Check back soon."
                                        }
                                    )
                                }

                                else -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        displayedEpisodes.take(25).forEach { episode ->
                                            EpisodeRow(
                                                episode = episode,
                                                anime = anime,
                                                progress = data.historyByEpisodeId[episode.id]?.let { entry ->
                                                    if (entry.durationMs > 0L) {
                                                        (entry.positionMs.toFloat() / entry.durationMs.toFloat())
                                                            .coerceIn(0f, 1f)
                                                    } else {
                                                        (entry.progressPercent.toFloat() / 100f)
                                                            .coerceIn(0f, 1f)
                                                    }
                                                },
                                                resumeMs = data.historyByEpisodeId[episode.id]?.positionMs ?: -1L,
                                                onPlay = { posMs ->
                                                    onPlayEpisode(anime.id, episode.id, posMs)
                                                }
                                            )
                                        }
                                        if (episodeSearchResults == null && episodesState.hasMore) {
                                            OutlinedButton(
                                                onClick = { viewModel.loadMoreEpisodes() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    if (episodesState.isLoadingMore) {
                                                        "Loading…"
                                                    } else {
                                                        "Load more episodes"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (related.isNotEmpty()) {
                        item {
                            Column {
                                SectionHeader(title = "More Like This")
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(related, key = { it.id }) { other ->
                                        KaiRoxPosterCard(
                                            anime = other,
                                            onClick = { onAnimeClick?.invoke(other.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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

@Composable
private fun DetailBackBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun DetailHeader(anime: Anime, onBack: () -> Unit) {
    val context = LocalContext.current
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 8.5f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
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
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = {
                        val shareText = buildString {
                            append("Watch ${anime.title} on KaiRox")
                            if (anime.releaseYear > 0L) append(" (${anime.releaseYear})")
                        }
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, shareText)
                                    .let { Intent.createChooser(it, "Share ${anime.title}") }
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = Color.White
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                AnifamAsyncImage(
                    url = anime.posterUrl,
                    contentDescription = anime.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (anime.alternateTitle.isNotBlank() &&
                    !anime.alternateTitle.equals(anime.title, ignoreCase = true)
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = anime.alternateTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (anime.rating > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AnifamAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", anime.rating),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    if (anime.releaseYear > 0L) {
                        Text(
                            text = anime.releaseYear.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (anime.episodeCount > 0L) {
                        Text(
                            text = "${anime.episodeCount} EP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (anime.type.isNotBlank()) {
                        MetaChip(text = anime.type.uppercase(Locale.US))
                    }
                    MetaChip(
                        text = if (anime.status.equals("completed", true)) "Completed" else "Ongoing"
                    )
                    if (anime.ageRating.isNotBlank()) {
                        MetaChip(text = anime.ageRating)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DetailActions(
    anime: Anime,
    watchlistStatus: WatchlistStatus?,
    localShelf: String?,
    isFavorite: Boolean,
    resumeEntry: com.example.data.model.WatchHistoryEntry?,
    firstEpisode: Episode?,
    onPlay: (episodeId: String, positionMs: Long) -> Unit,
    onSetStatus: (WatchlistStatus) -> Unit,
    onSetLocalShelf: (String) -> Unit,
    onRemoveFromList: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenEpisodes: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val inList = watchlistStatus != null || localShelf != null
    val listLabel = when {
        localShelf == "on_hold" -> "On Hold"
        localShelf == "dropped" -> "Dropped"
        watchlistStatus != null -> watchlistStatus.label
        else -> "My List"
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    when {
                        resumeEntry != null ->
                            onPlay(resumeEntry.episodeId, resumeEntry.positionMs)

                        firstEpisode != null -> onPlay(firstEpisode.id, -1L)
                        else -> onOpenEpisodes()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KairoxAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (resumeEntry != null) "Resume" else "Watch Now")
            }
            Box {
                OutlinedButton(
                    onClick = { menuOpen = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (inList) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (inList) KairoxAccent else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = listLabel,
                        color = if (inList) KairoxAccent else MaterialTheme.colorScheme.onBackground
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Watching") },
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.WATCHING) }
                    )
                    DropdownMenuItem(
                        text = { Text("Plan to Watch") },
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.PLAN_TO_WATCH) }
                    )
                    DropdownMenuItem(
                        text = { Text("Completed") },
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.COMPLETED) }
                    )
                    DropdownMenuItem(
                        text = { Text("On Hold") },
                        onClick = { menuOpen = false; onSetLocalShelf("on_hold") }
                    )
                    DropdownMenuItem(
                        text = { Text("Dropped") },
                        onClick = { menuOpen = false; onSetLocalShelf("dropped") }
                    )
                    if (inList) {
                        DropdownMenuItem(
                            text = { Text("Remove from Library") },
                            onClick = { menuOpen = false; onRemoveFromList() }
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onToggleFavorite,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) KairoxAccent else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenEpisodes,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View Episodes")
        }
    }
}

@Composable
private fun ExpandableSynopsis(text: String) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis
        )
        if (text.length > 220) {
            Text(
                text = if (expanded) "Show less" else "Read more",
                style = MaterialTheme.typography.labelLarge,
                color = KairoxAccent,
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun FactsGrid(anime: Anime, episodes: List<Episode>) {
    val audioKinds = episodes.map { it.audioType.trim().lowercase() }
        .filter { it.isNotBlank() }.distinct()
    val baseAudioLabel = when {
        audioKinds.any { it.contains("dub") } && audioKinds.any { it.contains("sub") } ->
            "Dub & Sub"

        audioKinds.any { it.contains("dub") } -> "English Dub"
        audioKinds.any { it.contains("sub") } -> "Subtitled (Japanese audio)"
        else -> null
    }
    // Extra audio languages probed from the actual episode files
    // (audioLanguages), beyond the English/Japanese pair the dub/sub
    // classification above already implies — e.g. Hindi on multi-audio
    // episodes. Names only; a language is listed when at least one
    // episode's file really carries it.
    val extraLanguageNames = episodes.flatMap { it.audioLanguages }
        .map { it.trim().lowercase() }
        .filter { it.isNotBlank() && it != "eng" && it != "jpn" }
        .distinct()
        .mapNotNull { code ->
            runCatching { Locale(code).displayLanguage }
                .getOrNull()?.takeIf { it.isNotBlank() }
                ?.replaceFirstChar { c -> c.uppercase() }
        }
        .distinct()
    val audioLabel = when {
        baseAudioLabel != null && extraLanguageNames.isNotEmpty() ->
            "$baseAudioLabel · ${extraLanguageNames.joinToString(", ")}"

        baseAudioLabel != null -> baseAudioLabel
        extraLanguageNames.isNotEmpty() -> extraLanguageNames.joinToString(", ")
        else -> null
    }
    val subKinds = episodes.map { it.subtitleType.trim().lowercase() }
        .filter { it.isNotBlank() && it != "none" }.distinct()
    val subLabel = when {
        subKinds.isEmpty() -> null
        subKinds.any { it.contains("hard") } -> "English (hardsub)"
        else -> "English"
    }
    val facts = buildList {
        add("Status" to if (anime.status.equals("completed", true)) "Completed" else "Ongoing")
        if (anime.type.isNotBlank()) add("Format" to anime.type.uppercase(Locale.US))
        if (anime.releaseYear > 0L) add("Released" to anime.releaseYear.toString())
        if (anime.episodeCount > 0L) add("Episodes" to anime.episodeCount.toString())
        if (anime.rating > 0.0) {
            add("Rating" to String.format(Locale.US, "%.1f / 10", anime.rating))
        }
        if (anime.ageRating.isNotBlank()) add("Age Rating" to anime.ageRating)
        if (audioLabel != null) add("Audio" to audioLabel)
        if (subLabel != null) add("Subtitles" to subLabel)
    }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "Details",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        facts.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { (label, value) ->
                    FactCell(label = label, value = value, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        if (anime.genreNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Genres",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(anime.genreNames, key = { it }) { genre ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FactCell(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    anime: Anime,
    progress: Float?,
    resumeMs: Long,
    onPlay: (positionMs: Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay(if (progress != null && progress < 0.95f) resumeMs else -1L) }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(118.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AnifamAsyncImage(
                url = episode.thumbnailUrl.ifBlank { anime.posterUrl },
                contentDescription = episode.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x990B0B0E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
            if (progress != null) {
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
                text = "${episode.episodeNumber}. ${episode.title.ifBlank { "Episode ${episode.episodeNumber}" }}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = buildString {
                append("S${episode.seasonNumber} E${episode.episodeNumber}")
                if (episode.durationSeconds > 0L) {
                    append(" • ${episode.durationSeconds / 60} min")
                }
                if (episode.audioType.isNotBlank()) {
                    append(" • ${episode.audioType.replaceFirstChar { it.uppercase() }}")
                }
            }
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        EpisodeDownloadButton(
            episode = episode,
            animeTitle = anime.title,
            animePosterUrl = anime.posterUrl,
            onPlayOffline = { onPlay(-1L) }
        )
    }
}

/**
 * Full episodes screen (1.7.0): season chips + the complete paginated
 * episode list for one title, reusing the detail view model.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodesListScreen(
    viewModel: AnimeDetailViewModel,
    onPlayEpisode: (animeId: String, episodeId: String, positionMs: Long) -> Unit,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()

    val data = (detailState as? UiState.Success)?.data
    val animeTitle = data?.anime?.title ?: "Episodes"
    val seasons = data?.seasons.orEmpty()
    val historyMap = data?.historyByEpisodeId.orEmpty()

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
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            if (seasons.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(seasons, key = { it.id }) { season ->
                            FilterChip(
                                selected = episodesState.selectedSeasonId == season.id,
                                onClick = { viewModel.selectSeason(season.id) },
                                label = {
                                    Text(
                                        season.title.ifBlank { "Season ${season.seasonNumber}" }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KairoxAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
            when {
                episodesState.isLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = KairoxAccent)
                        }
                    }
                }

                episodesState.errorMessage != null && episodesState.episodes.isEmpty() -> {
                    item {
                        AnifamErrorState(
                            message = episodesState.errorMessage!!,
                            onRetry = { viewModel.loadInitialEpisodes() }
                        )
                    }
                }

                episodesState.episodes.isEmpty() -> {
                    item {
                        AnifamEmptyState(
                            title = "No episodes yet",
                            subtitle = "Episodes for this title haven't been added yet."
                        )
                    }
                }

                else -> {
                    items(episodesState.episodes, key = { it.id }) { episode ->
                        val anime = data?.anime
                        if (anime != null) {
                            EpisodeRow(
                                episode = episode,
                                anime = anime,
                                progress = historyMap[episode.id]?.let { entry ->
                                    if (entry.durationMs > 0L) {
                                        (entry.positionMs.toFloat() / entry.durationMs.toFloat())
                                            .coerceIn(0f, 1f)
                                    } else {
                                        (entry.progressPercent.toFloat() / 100f).coerceIn(0f, 1f)
                                    }
                                },
                                resumeMs = historyMap[episode.id]?.positionMs ?: -1L,
                                onPlay = { posMs ->
                                    onPlayEpisode(anime.id, episode.id, posMs)
                                }
                            )
                        }
                    }
                    if (episodesState.hasMore) {
                        item {
                            OutlinedButton(
                                onClick = { viewModel.loadMoreEpisodes() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    if (episodesState.isLoadingMore) "Loading…" else "Load more episodes"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
