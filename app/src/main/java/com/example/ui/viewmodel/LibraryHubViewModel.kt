package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalShelfEntry
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.Anime
import com.example.data.model.FavoriteEntry
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.model.WatchlistStatus
import com.example.data.remote.UserDataRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The six Library shelves (spec §10). WATCHING / PLAN_TO_WATCH /
 *  COMPLETED live in Firestore watchlists; ON_HOLD / DROPPED live in the
 *  on-device DataStore shelves (Firestore rules permit only the three
 *  watchlist statuses); FAVORITES is the Firestore favorites list. */
enum class LibraryShelf(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PLAN_TO_WATCH("Plan to Watch"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped"),
    FAVORITES("Favorites")
}

data class LibraryItem(
    val animeId: String,
    val animeTitle: String,
    val posterUrl: String,
    val shelf: LibraryShelf
)

data class LibraryHubData(
    val items: List<LibraryItem> = emptyList(),
    val history: List<WatchHistoryEntry> = emptyList(),
    val continueWatching: List<WatchHistoryEntry> = emptyList(),
    val episodesWatched: Int = 0,
    val completedEpisodes: Int = 0,
    val signedIn: Boolean = false
) {
    fun itemsFor(shelf: LibraryShelf): List<LibraryItem> = items.filter { it.shelf == shelf }
    fun countFor(shelf: LibraryShelf): Int = items.count { it.shelf == shelf }
}

class LibraryHubViewModel(
    private val userDataRepository: UserDataRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val isSignedIn: Boolean = currentUserId.isNotBlank()

    private val watchlistFlow = if (isSignedIn) {
        userDataRepository.observeWatchlist(currentUserId)
    } else {
        flowOf(emptyList<WatchlistEntry>())
    }
    private val favoritesFlow = if (isSignedIn) {
        userDataRepository.observeFavorites(currentUserId)
    } else {
        flowOf(emptyList<FavoriteEntry>())
    }
    private val historyFlow = if (isSignedIn) {
        userDataRepository.observeWatchHistory(currentUserId)
    } else {
        flowOf(emptyList<WatchHistoryEntry>())
    }

    val uiState: StateFlow<UiState<LibraryHubData>> = combine(
        watchlistFlow,
        favoritesFlow,
        historyFlow,
        preferencesDataStore.preferencesFlow
    ) { watchlist, favorites, history, prefs ->
        val localByAnime = prefs.localShelves.associateBy { it.animeId }
        val items = mutableListOf<LibraryItem>()
        // Local shelves win over Firestore rows for the same title (the
        // writers keep them mutually exclusive; this is belt-and-braces).
        for (entry in watchlist) {
            if (entry.animeId in localByAnime) continue
            val shelf = when (WatchlistStatus.fromSerialized(entry.status)) {
                WatchlistStatus.WATCHING -> LibraryShelf.WATCHING
                WatchlistStatus.COMPLETED -> LibraryShelf.COMPLETED
                WatchlistStatus.PLAN_TO_WATCH -> LibraryShelf.PLAN_TO_WATCH
            }
            items += LibraryItem(entry.animeId, entry.animeTitle, entry.posterUrl, shelf)
        }
        for (shelfEntry in prefs.localShelves) {
            val shelf = when (shelfEntry.status) {
                "on_hold" -> LibraryShelf.ON_HOLD
                "dropped" -> LibraryShelf.DROPPED
                else -> continue
            }
            items += LibraryItem(
                shelfEntry.animeId, shelfEntry.animeTitle, shelfEntry.posterUrl, shelf
            )
        }
        for (fav in favorites) {
            items += LibraryItem(fav.animeId, fav.animeTitle, fav.posterUrl, LibraryShelf.FAVORITES)
        }
        val distinctEpisodes = history.distinctBy { it.episodeId }
        UiState.Success(
            LibraryHubData(
                items = items,
                history = history,
                continueWatching = history.filter { !it.completed && it.positionMs > 0L },
                episodesWatched = distinctEpisodes.size,
                completedEpisodes = distinctEpisodes.count { it.completed },
                signedIn = currentUserId.isNotBlank()
            )
        ) as UiState<LibraryHubData>
    }.catch { error ->
        val root = unwrapFirestoreError(error)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load your library"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    /** Moves an item to another shelf, crossing the Firestore/local
     *  boundary as needed. Favorites is a flag, not a shelf: moving to
     *  Favorites only makes sense from a non-favorite shelf and keeps the
     *  current shelf; this function handles the five status shelves. */
    fun moveToShelf(item: LibraryItem, target: LibraryShelf) {
        if (target == LibraryShelf.FAVORITES || target == item.shelf) return
        viewModelScope.launch {
            when (target) {
                LibraryShelf.ON_HOLD, LibraryShelf.DROPPED -> {
                    val status = if (target == LibraryShelf.ON_HOLD) "on_hold" else "dropped"
                    preferencesDataStore.setLocalShelf(
                        item.animeId, status, item.animeTitle, item.posterUrl
                    )
                    if (isSignedIn) {
                        userDataRepository.removeFromWatchlist(currentUserId, item.animeId)
                    }
                    _feedbackMessage.value = "Moved to ${target.label}"
                }

                else -> {
                    if (!isSignedIn) {
                        _feedbackMessage.value = "Sign in to use your library"
                        return@launch
                    }
                    val status = when (target) {
                        LibraryShelf.WATCHING -> WatchlistStatus.WATCHING
                        LibraryShelf.COMPLETED -> WatchlistStatus.COMPLETED
                        else -> WatchlistStatus.PLAN_TO_WATCH
                    }
                    val anime = Anime(
                        id = item.animeId,
                        title = item.animeTitle,
                        posterUrl = item.posterUrl
                    )
                    userDataRepository.setWatchlistStatus(currentUserId, anime, status)
                        .onSuccess {
                            preferencesDataStore.removeLocalShelf(item.animeId)
                            _feedbackMessage.value = "Moved to ${target.label}"
                        }
                        .onFailure {
                            _feedbackMessage.value =
                                it.localizedMessage ?: "Could not move this title"
                        }
                }
            }
        }
    }

    fun removeItem(item: LibraryItem) {
        viewModelScope.launch {
            when (item.shelf) {
                LibraryShelf.FAVORITES -> {
                    if (isSignedIn) {
                        userDataRepository.removeFavorite(currentUserId, item.animeId)
                    }
                }

                LibraryShelf.ON_HOLD, LibraryShelf.DROPPED ->
                    preferencesDataStore.removeLocalShelf(item.animeId)

                else -> {
                    if (isSignedIn) {
                        userDataRepository.removeFromWatchlist(currentUserId, item.animeId)
                    }
                }
            }
            _feedbackMessage.value = "Removed from Library"
        }
    }

    fun deleteHistoryEntry(historyId: String) {
        if (!isSignedIn) return
        viewModelScope.launch {
            userDataRepository.deleteWatchHistoryEntry(currentUserId, historyId)
                .onSuccess { _feedbackMessage.value = "History entry removed" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to remove" }
        }
    }

    fun clearHistory() {
        if (!isSignedIn) return
        viewModelScope.launch {
            userDataRepository.clearWatchHistory(currentUserId)
                .onSuccess { _feedbackMessage.value = "Watch history cleared" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to clear history" }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
