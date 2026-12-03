package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.FavoriteEntry
import com.example.data.model.Season
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.model.WatchlistStatus
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.CatalogRepository
import com.example.data.remote.UserDataRepository
import com.example.data.remote.unwrapFirestoreError
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnimeDetailData(
    val anime: Anime,
    val seasons: List<Season> = emptyList(),
    val watchlistStatus: WatchlistStatus? = null,
    val isFavorite: Boolean = false,
    val historyByEpisodeId: Map<String, WatchHistoryEntry> = emptyMap(),
    val latestWatchedEntry: WatchHistoryEntry? = null
)

data class EpisodesPaginationState(
    val selectedSeasonId: String? = null,
    val episodes: List<Episode> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null
)

class AnimeDetailViewModel(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val currentUserId: String,
    private val animeId: String,
    initialSeasonId: String? = null,
    private val preferencesDataStore: UserPreferencesDataStore? = null
) : ViewModel() {


    private val _episodesState = MutableStateFlow(EpisodesPaginationState(selectedSeasonId = initialSeasonId))
    val episodesState: StateFlow<EpisodesPaginationState> = _episodesState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    // Episode search (detail screen): when the query is non-blank, the VM loads
    // every episode of the selected season and filters client-side, because the
    // paginated list alone cannot search beyond its loaded pages.
    private val _episodeSearchQuery = MutableStateFlow("")
    val episodeSearchQuery: StateFlow<String> = _episodeSearchQuery.asStateFlow()
    private val _episodeSearchResults = MutableStateFlow<List<Episode>?>(null)
    val episodeSearchResults: StateFlow<List<Episode>?> = _episodeSearchResults.asStateFlow()
    private var episodeSearchJob: Job? = null

    fun setEpisodeSearchQuery(query: String) {
        _episodeSearchQuery.value = query
        episodeSearchJob?.cancel()
        if (query.isBlank()) {
            _episodeSearchResults.value = null
            return
        }
        episodeSearchJob = viewModelScope.launch {
            delay(300L)
            val seasonId = _episodesState.value.selectedSeasonId
            val all = mutableListOf<Episode>()
            var snapshot: DocumentSnapshot? = null
            var hasMore = true
            var pages = 0
            while (hasMore && pages < 20) {
                val page = catalogRepository.loadEpisodesPageForAnime(
                    animeId = animeId,
                    seasonId = seasonId,
                    pageSize = 100L,
                    lastSnapshot = snapshot
                ).getOrNull() ?: break
                all.addAll(page.items)
                snapshot = page.lastSnapshot
                hasMore = page.hasMore
                pages++
            }
            val q = query.trim()
            val numberQuery = q.toLongOrNull()
            _episodeSearchResults.value = all.filter { ep ->
                ep.title.contains(q, ignoreCase = true) ||
                    (numberQuery != null && ep.episodeNumber == numberQuery)
            }.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
        }
    }

    private fun clearEpisodeSearch() {
        episodeSearchJob?.cancel()
        _episodeSearchQuery.value = ""
        _episodeSearchResults.value = null
    }

    private var lastEpisodeSnapshot: DocumentSnapshot? = null
    private val loadedEpisodes = mutableListOf<Episode>()

    // Guests have no personal lists; only query Firestore for signed-in users.
    private val watchlistFlow = if (currentUserId.isBlank()) {
        flowOf(emptyList<WatchlistEntry>())
    } else {
        userDataRepository.observeWatchlist(currentUserId)
    }
    private val favoritesFlow = if (currentUserId.isBlank()) {
        flowOf(emptyList<FavoriteEntry>())
    } else {
        userDataRepository.observeFavorites(currentUserId)
    }
    private val historyFlow = if (currentUserId.isBlank()) {
        flowOf(emptyList<WatchHistoryEntry>())
    } else {
        userDataRepository.observeWatchHistory(currentUserId)
    }

    val detailState: StateFlow<UiState<AnimeDetailData>> = combine(
        catalogRepository.observeAnimeById(animeId),
        catalogRepository.observeSeasonsForAnime(animeId),
        watchlistFlow,
        favoritesFlow,
        historyFlow
    ) { anime, seasons, watchlist, favorites, history ->
        if (anime == null) {
            UiState.Error("Anime not found or no longer published.")
        } else {
            val wlEntry = watchlist.firstOrNull { it.animeId == animeId }
            val wlStatus = wlEntry?.let { WatchlistStatus.fromSerialized(it.status) }
            val isFav = favorites.any { it.animeId == animeId }
            val animeHistory = history.filter { it.animeId == animeId }
            val historyMap = animeHistory.associateBy { it.episodeId }
            val latest = animeHistory.firstOrNull()
            UiState.Success(
                AnimeDetailData(
                    anime = anime,
                    seasons = seasons,
                    watchlistStatus = wlStatus,
                    isFavorite = isFav,
                    historyByEpisodeId = historyMap,
                    latestWatchedEntry = latest
                )
            )
        }
    }.catch { error ->
        val root = unwrapFirestoreError(error)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load anime details"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    /**
     * Related titles (1.7.0): published catalog entries sharing at least
     * one genre with this title, ranked by shared-genre count then
     * popularity. Empty until the detail loads.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val relatedState: StateFlow<List<Anime>> = detailState
        .map { (it as? UiState.Success)?.data?.anime }
        .distinctUntilChanged { a, b -> a?.id == b?.id }
        .flatMapLatest { anime ->
            if (anime == null) {
                flowOf(emptyList())
            } else {
                catalogRepository.observePublishedAnime(200L).map { all ->
                    val myGenres = anime.genreNames.map { it.lowercase() }.toSet()
                    all.filter { other ->
                        other.id != anime.id &&
                            other.genreNames.any { it.lowercase() in myGenres }
                    }.map { other ->
                        other to other.genreNames.count { it.lowercase() in myGenres }
                    }.sortedWith(
                        compareByDescending<Pair<Anime, Int>> { it.second }
                            .thenByDescending { it.first.popularityScore }
                    ).map { it.first }.take(12)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    /** Local shelf status for this title ("on_hold" / "dropped"), or null. */
    val localShelfStatus: StateFlow<String?> =
        (preferencesDataStore?.preferencesFlow?.map { prefs ->
            prefs.localShelves.firstOrNull { it.animeId == animeId }?.status
        } ?: flowOf(null))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    /**
     * Moves this title to a local shelf (On Hold / Dropped). These two
     * statuses cannot be written to Firestore (rules permit only the
     * three watchlist statuses), so the title leaves the Firestore
     * watchlist and lives on the device shelf instead — one source of
     * truth per title.
     */
    fun setLocalShelf(anime: Anime, status: String) {
        val store = preferencesDataStore ?: return
        viewModelScope.launch {
            store.setLocalShelf(anime.id, status, anime.title, anime.posterUrl)
            if (currentUserId.isNotBlank()) {
                userDataRepository.removeFromWatchlist(currentUserId, anime.id)
            }
            _actionMessage.value = when (status) {
                "on_hold" -> "Saved to Library (On Hold)"
                "dropped" -> "Saved to Library (Dropped)"
                else -> "Saved to Library"
            }
        }
    }

    fun clearLocalShelf() {
        val store = preferencesDataStore ?: return
        viewModelScope.launch { store.removeLocalShelf(animeId) }
    }

    init {
        loadInitialEpisodes(initialSeasonId)
    }

    fun selectSeason(seasonId: String?) {
        if (_episodesState.value.selectedSeasonId == seasonId && loadedEpisodes.isNotEmpty()) return
        clearEpisodeSearch()
        loadInitialEpisodes(seasonId)
    }

    fun loadInitialEpisodes(seasonId: String? = _episodesState.value.selectedSeasonId) {
        viewModelScope.launch {
            _episodesState.update {
                it.copy(
                    selectedSeasonId = seasonId,
                    isLoading = true,
                    errorMessage = null
                )
            }
            lastEpisodeSnapshot = null
            loadedEpisodes.clear()
            catalogRepository.loadEpisodesPageForAnime(
                animeId = animeId,
                seasonId = seasonId,
                pageSize = 25L,
                lastSnapshot = null
            ).onSuccess { page ->
                loadedEpisodes.addAll(page.items)
                lastEpisodeSnapshot = page.lastSnapshot
                _episodesState.update {
                    it.copy(
                        episodes = loadedEpisodes.toList(),
                        isLoading = false,
                        hasMore = page.hasMore
                    )
                }
            }.onFailure { err ->
                _episodesState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Failed to load episodes"
                    )
                }
            }
        }
    }

    fun loadMoreEpisodes() {
        val current = _episodesState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        viewModelScope.launch {
            _episodesState.update { it.copy(isLoadingMore = true) }
            catalogRepository.loadEpisodesPageForAnime(
                animeId = animeId,
                seasonId = current.selectedSeasonId,
                pageSize = 25L,
                lastSnapshot = lastEpisodeSnapshot
            ).onSuccess { page ->
                val existingIds = loadedEpisodes.map { it.id }.toHashSet()
                loadedEpisodes.addAll(page.items.filter { it.id !in existingIds })
                lastEpisodeSnapshot = page.lastSnapshot
                _episodesState.update {
                    it.copy(
                        episodes = loadedEpisodes.sortedWith(compareBy({ ep -> ep.seasonNumber }, { ep -> ep.episodeNumber })),
                        isLoadingMore = false,
                        hasMore = page.hasMore
                    )
                }
            }.onFailure { err ->
                _episodesState.update {
                    it.copy(
                        isLoadingMore = false,
                        errorMessage = err.localizedMessage ?: "Failed to load more episodes"
                    )
                }
            }
        }
    }

    fun setWatchlistStatus(anime: Anime, status: WatchlistStatus) {
        if (currentUserId.isBlank()) {
            _actionMessage.value = "Sign in to save titles to your list"
            return
        }
        viewModelScope.launch {
            preferencesDataStore?.removeLocalShelf(anime.id)
            userDataRepository.setWatchlistStatus(currentUserId, anime, status)
                .onSuccess { _actionMessage.value = "Saved to Watchlist (${status.label})" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Watchlist update failed" }
        }
    }

    fun removeFromWatchlist(animeId: String) {
        if (currentUserId.isBlank()) {
            _actionMessage.value = "Sign in to save titles to your list"
            return
        }
        viewModelScope.launch {
            userDataRepository.removeFromWatchlist(currentUserId, animeId)
                .onSuccess { _actionMessage.value = "Removed from Watchlist" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to remove" }
        }
    }

    fun toggleFavorite(anime: Anime, currentlyFavorite: Boolean) {
        if (currentUserId.isBlank()) {
            _actionMessage.value = "Sign in to save titles to your list"
            return
        }
        viewModelScope.launch {
            userDataRepository.toggleFavorite(currentUserId, anime, currentlyFavorite)
                .onSuccess {
                    _actionMessage.value = if (currentlyFavorite) "Removed from Favorites" else "Added to Favorites"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Favorite update failed" }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
