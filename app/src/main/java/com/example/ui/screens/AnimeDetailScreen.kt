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
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistStatus
import com.example.ui.components.AnifamAsyncImage
import com.example.ui.components.AnifamErrorState
import com.example.ui.components.EpisodeDownloadButton
import com.example.ui.components.XAnimeRail
import com.example.ui.components.XBackdropArt
import com.example.ui.components.XChip
import com.example.ui.components.XEmptyState
import com.example.ui.components.XPosterArt
import com.example.ui.components.XSectionHeader
import com.example.ui.components.XSmallBadge
import com.example.ui.theme.AnifamAmber
import com.example.ui.theme.KairoxAccent
import com.example.ui.viewmodel.AnimeDetailViewModel
import java.util.Locale

/**
 * Anime details (1.9.0, AnimeX theme): backdrop header with gradient
 * fade, poster + title block, Watch Now / watchlist status menu /
 * Favorite / Share actions, synopsis, genre chips, a details list
 * (status, format, year, episodes, rating, audio + subtitle
 * availability derived from the episode records), season chips with a
 * searchable paginated episode list, and a related rail. Rows with no
 * underlying catalog data are omitted, never invented. The Episode
 * model carries no filler flag, so no FILLER badge is rendered.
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
                        XEmptyState(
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
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item {
                        DetailHeader(
                            anime = anime,
                            episodes = episodesState.episodes,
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
                                ExpandableSynopsis(text = anime.synopsis)
                            }
                        }
                    }
                    item {
                        DetailsBlock(
                            anime = anime,
                            episodes = episodesState.episodes
                        )
                    }
                    item {
                        Column {
                            XSectionHeader(
                                title = "Episodes",
                                action = "View all",
                                onAction = {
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
                                        XChip(
                                            label = season.title.ifBlank {
                                                "Season ${season.seasonNumber}"
                                            },
                                            active = episodesState.selectedSeasonId == season.id,
                                            onClick = { viewModel.selectSeason(season.id) }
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
                                    XEmptyState(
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
                                                progress = watchedProgress(data.historyByEpisodeId[episode.id]),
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
                                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(12.dp)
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
                            XAnimeRail(title = "More Like This", items = related) { other ->
                                onAnimeClick?.invoke(other.id)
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

/** Watched fraction (0f..1f) for one episode from its history entry. */
private fun watchedProgress(entry: WatchHistoryEntry?): Float? =
    entry?.let {
        if (it.durationMs > 0L) {
            (it.positionMs.toFloat() / it.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            (it.progressPercent.toFloat() / 100f).coerceIn(0f, 1f)
        }
    }

/**
 * Short audio-availability label ("Dub & Sub" / "English Dub" /
 * "Subtitled") derived from the episodes' audioType classification —
 * the same derivation the details list uses. Null when no episode
 * carries a classification.
 */
private fun audioShortLabel(episodes: List<Episode>): String? {
    val audioKinds = episodes.map { it.audioType.trim().lowercase() }
        .filter { it.isNotBlank() }.distinct()
    return when {
        audioKinds.any { it.contains("dub") } && audioKinds.any { it.contains("sub") } ->
            "Dub & Sub"

        audioKinds.any { it.contains("dub") } -> "English Dub"
        audioKinds.any { it.contains("sub") } -> "Subtitled"
        else -> null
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
private fun DetailHeader(anime: Anime, episodes: List<Episode>, onBack: () -> Unit) {
    val context = LocalContext.current
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            XBackdropArt(anime = anime, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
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
                    .aspectRatio(0.70f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                XPosterArt(anime = anime, modifier = Modifier.fillMaxSize())
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (anime.alternateTitle.isNotBlank() &&
                    !anime.alternateTitle.equals(anime.title, ignoreCase = true)
                ) {
                    Text(
                        text = anime.alternateTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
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
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                val metaLine = buildList {
                    if (anime.releaseYear > 0L) add(anime.releaseYear.toString())
                    if (anime.type.isNotBlank()) add(anime.type.uppercase(Locale.US))
                    add(if (anime.status.equals("completed", true)) "Completed" else "Ongoing")
                    if (anime.ageRating.isNotBlank()) add(anime.ageRating)
                }.joinToString(" · ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val episodesLine = buildString {
                    if (anime.episodeCount > 0L) {
                        append("${anime.episodeCount} episode")
                        if (anime.episodeCount != 1L) append("s")
                    }
                    val audio = audioShortLabel(episodes)
                    if (audio != null) {
                        if (isNotEmpty()) append(" · ")
                        append(audio)
                    }
                }
                if (episodesLine.isNotBlank()) {
                    Text(
                        text = episodesLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailActions(
    anime: Anime,
    watchlistStatus: WatchlistStatus?,
    localShelf: String?,
    isFavorite: Boolean,
    resumeEntry: WatchHistoryEntry?,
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
        else -> "Watchlist"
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (resumeEntry != null) "Resume" else "Watch Now",
                    fontWeight = FontWeight.Bold
                )
            }
            Box {
                OutlinedButton(
                    onClick = { menuOpen = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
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
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.WATCHING) },
                        trailingIcon = if (watchlistStatus == WatchlistStatus.WATCHING) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Plan to Watch") },
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.PLAN_TO_WATCH) },
                        trailingIcon = if (watchlistStatus == WatchlistStatus.PLAN_TO_WATCH) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Completed") },
                        onClick = { menuOpen = false; onSetStatus(WatchlistStatus.COMPLETED) },
                        trailingIcon = if (watchlistStatus == WatchlistStatus.COMPLETED) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("On Hold") },
                        onClick = { menuOpen = false; onSetLocalShelf("on_hold") },
                        trailingIcon = if (localShelf == "on_hold") {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Dropped") },
                        onClick = { menuOpen = false; onSetLocalShelf("dropped") },
                        trailingIcon = if (localShelf == "dropped") {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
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
            shape = RoundedCornerShape(12.dp),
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
            style = MaterialTheme.typography.bodyLarge,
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
private fun DetailsBlock(anime: Anime, episodes: List<Episode>) {
    val baseAudioLabel = audioShortLabel(episodes)?.let {
        if (it == "Subtitled") "Subtitled (Japanese audio)" else it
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
        if (anime.genreNames.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(anime.genreNames, key = { it }) { genre ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
        facts.forEach { (label, value) ->
            MetaRow(label = label, value = value)
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(104.dp)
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
                    .size(26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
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
                text = "E${episode.episodeNumber} · ${episode.title.ifBlank { "Episode ${episode.episodeNumber}" }}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = buildString {
                append("S${episode.seasonNumber} E${episode.episodeNumber}")
                if (episode.durationSeconds > 0L) {
                    append(" · ${episode.durationSeconds / 60} min")
                }
            }
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val audioKind = episode.audioType.trim().lowercase()
            if (audioKind.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    if (audioKind.contains("sub")) {
                        XSmallBadge("SUB")
                    }
                    if (audioKind.contains("dub")) {
                        XSmallBadge("DUB", accent = true)
                    }
                }
            }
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
 * Full episodes screen: season chips + the complete paginated episode
 * list for one title, reusing the detail view model.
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
                            XChip(
                                label = season.title.ifBlank { "Season ${season.seasonNumber}" },
                                active = episodesState.selectedSeasonId == season.id,
                                onClick = { viewModel.selectSeason(season.id) }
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
                        XEmptyState(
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
                                progress = watchedProgress(historyMap[episode.id]),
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
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp)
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
