package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.AppSettings
import com.example.data.model.Episode
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.model.WatchlistStatus
import com.example.data.remote.CatalogRepository
import com.example.data.remote.UserDataRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeData(
    val featuredAnime: List<Anime> = emptyList(),
    val trendingAnime: List<Anime> = emptyList(),
    // Top 10 chart: published anime ranked by popularityScore (existing field).
    val top10Anime: List<Anime> = emptyList(),
    // Top Rated rail (1.6.0): published anime with a rating, best first.
    val topRatedAnime: List<Anime> = emptyList(),
    val popularAnime: List<Anime> = emptyList(),
    // Recommended For You (1.7.0): titles sharing genres with the user's
    // watch history (unwatched first); for guests / no history it falls
    // back to the highest-rated unwatched-feeling picks by popularity.
    val recommendedAnime: List<Anime> = emptyList(),
    // Upcoming (1.7.0): published catalog titles with no episodes yet —
    // announced entries the user can already browse and list.
    val upcomingAnime: List<Anime> = emptyList(),
    val recentlyAddedAnime: List<Anime> = emptyList(),
    val latestEpisodes: List<Episode> = emptyList(),
    val continueWatching: List<WatchHistoryEntry> = emptyList(),
    // Catalog format type (TV/ONA/Movie…) per anime id, for the Continue
    // Watching poster badges. History entries don't carry the type, so it
    // is resolved from the already-loaded catalog list — no extra reads.
    val continueWatchingTypes: Map<String, String> = emptyMap(),
    val genres: List<Genre> = emptyList(),
    val genreSections: Map<Genre, List<Anime>> = emptyMap(),
    val appSettings: AppSettings? = null,
    // First playable episode per featured anime, so the hero Play button plays
    // instead of only opening the detail screen.
    val featuredPlayTargets: Map<String, Episode> = emptyMap(),
    // Anime ids currently on the signed-in user's list (hero "+ My List" state).
    val myListAnimeIds: Set<String> = emptySet()
)

class HomeViewModel(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val currentUserId: String
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)
    private val appSettingsFlow = MutableStateFlow<AppSettings?>(null)

    // Guests have no watch history; only query Firestore for signed-in users.
    private val watchHistoryFlow = if (currentUserId.isBlank()) {
        flowOf(emptyList<WatchHistoryEntry>())
    } else {
        userDataRepository.observeWatchHistory(currentUserId)
    }

    // Guests have no personal list either; the hero button prompts sign-in instead.
    private val watchlistFlow = if (currentUserId.isBlank()) {
        flowOf(emptyList<WatchlistEntry>())
    } else {
        userDataRepository.observeWatchlist(currentUserId)
    }

    private var latestWatchlist: List<WatchlistEntry> = emptyList()
    private val featuredTargetCache = mutableMapOf<String, Episode>()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage

    init {
        viewModelScope.launch {
            watchlistFlow.collect { entries -> latestWatchlist = entries }
        }
    }

    init {
        loadAppSettings()
    }

    private fun loadAppSettings() {
        viewModelScope.launch {
            // Banner / maintenance settings live in appSettings/mobile (the
            // doc the admin panel writes and the update checker reads).
            // Fall back to the legacy appSettings/public doc only when the
            // mobile doc is missing, so older behaviour is preserved.
            val mobile = catalogRepository.getMobileAppSettings().getOrNull()
            if (mobile != null) {
                appSettingsFlow.value = mobile
            } else {
                catalogRepository.getPublicAppSettings().onSuccess { settings ->
                    if (settings != null) appSettingsFlow.value = settings
                }
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<HomeData>> = refreshTrigger
        .flatMapLatest {
            combine(
                catalogRepository.observePublishedAnime(80L),
                catalogRepository.observeGenres(),
                catalogRepository.observeLatestEpisodes(24L),
                watchHistoryFlow,
                appSettingsFlow
            ) { animeList, genres, latestEpisodes, history, settings ->
                val featured = animeList.filter { it.featured }
                    .ifEmpty { animeList.sortedByDescending { it.popularityScore }.take(5) }
                val trending = animeList.filter { it.trending }
                    .ifEmpty { animeList.sortedByDescending { it.popularityScore }.take(12) }
                val top10 = animeList
                    .sortedByDescending { it.popularityScore }
                    .take(10)
                val topRated = animeList
                    .filter { it.rating > 0.0 }
                    .sortedByDescending { it.rating }
                    .take(12)
                val popular = animeList.filter { it.popular }
                    .ifEmpty { animeList.sortedByDescending { it.rating }.take(12) }
                val recentlyAdded = animeList
                    .sortedByDescending { (it.createdAt ?: it.updatedAt)?.seconds ?: 0L }
                    .take(12)
                val continueWatching = history.filter { !it.completed && it.positionMs > 0L }.take(12)
                val watchedIds = history.map { it.animeId }.toSet()
                val watchedGenres = animeList
                    .filter { it.id in watchedIds }
                    .flatMap { it.genreNames.map { g -> g.lowercase() } }
                    .groupingBy { it }
                    .eachCount()
                val recommended = if (watchedGenres.isEmpty()) {
                    animeList
                        .filter { it.id !in watchedIds && it.episodeCount > 0L }
                        .sortedByDescending { it.popularityScore }
                        .take(12)
                } else {
                    animeList
                        .filter { it.id !in watchedIds && it.episodeCount > 0L }
                        .map { anime ->
                            val score = anime.genreNames.sumOf {
                                watchedGenres[it.lowercase()] ?: 0
                            }
                            anime to score
                        }
                        .filter { it.second > 0 }
                        .sortedWith(
                            compareByDescending<Pair<Anime, Int>> { it.second }
                                .thenByDescending { it.first.popularityScore }
                        )
                        .map { it.first }
                        .take(12)
                }
                val upcoming = animeList
                    .filter { it.episodeCount == 0L }
                    .sortedByDescending { it.popularityScore }
                    .take(12)

                // Resolve the first playable episode for each featured title so the
                // hero Play button can start playback directly (one small read each).
                val playTargets = mutableMapOf<String, Episode>()
                for (anime in featured.take(5)) {
                    val cached = featuredTargetCache[anime.id]
                    if (cached != null) {
                        playTargets[anime.id] = cached
                    } else {
                        val first = catalogRepository.loadEpisodesPageForAnime(
                            animeId = anime.id,
                            pageSize = 1L
                        ).getOrNull()?.items?.firstOrNull()
                        if (first != null) {
                            featuredTargetCache[anime.id] = first
                            playTargets[anime.id] = first
                        }
                    }
                }

                val genreSections = linkedMapOf<Genre, List<Anime>>()
                for (genre in genres.take(6)) {
                    val matching = animeList.filter { anime ->
                        anime.genreIds.any { it.equals(genre.id, ignoreCase = true) } ||
                            anime.genreNames.any { it.equals(genre.name, ignoreCase = true) }
                    }
                    if (matching.isNotEmpty()) {
                        genreSections[genre] = matching.take(10)
                    }
                }

                UiState.Success(
                    HomeData(
                        featuredAnime = featured,
                        trendingAnime = trending,
                        top10Anime = top10,
                        topRatedAnime = topRated,
                        popularAnime = popular,
                        recommendedAnime = recommended,
                        upcomingAnime = upcoming,
                        recentlyAddedAnime = recentlyAdded,
                        latestEpisodes = latestEpisodes,
                        continueWatching = continueWatching,
                        continueWatchingTypes = animeList
                            .filter { it.type.isNotBlank() }
                            .associate { it.id to it.type },
                        genres = genres,
                        genreSections = genreSections,
                        appSettings = settings,
                        featuredPlayTargets = playTargets
                    )
                ) as UiState<HomeData>
            }.catch { error ->
                val root = unwrapFirestoreError(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load KaiRox home catalog"))
            }
        }
        .combine(watchlistFlow) { data, entries ->
            when (data) {
                is UiState.Success -> UiState.Success(
                    data.data.copy(myListAnimeIds = entries.map { it.animeId }.toSet())
                )

                else -> data
            }
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load KaiRox home catalog"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun refresh() {
        loadAppSettings()
        refreshTrigger.value += 1
    }

    /** Hero "+ My List" action: adds with Plan to Watch, or removes when already listed. */
    fun toggleHeroMyList(anime: Anime) {
        if (currentUserId.isBlank()) {
            _userMessage.value = "Sign in to save titles to your list"
            return
        }
        viewModelScope.launch {
            if (latestWatchlist.any { it.animeId == anime.id }) {
                userDataRepository.removeFromWatchlist(currentUserId, anime.id)
                    .onSuccess { _userMessage.value = "Removed from My List" }
                    .onFailure {
                        _userMessage.value = it.localizedMessage ?: "Could not update My List"
                    }
            } else {
                userDataRepository.setWatchlistStatus(
                    currentUserId,
                    anime,
                    WatchlistStatus.PLAN_TO_WATCH
                ).onSuccess { _userMessage.value = "Added to My List" }
                    .onFailure {
                        _userMessage.value = it.localizedMessage ?: "Could not update My List"
                    }
            }
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }
}
