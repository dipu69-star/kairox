package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.FavoriteEntry
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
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

data class MyListData(
    val watchlist: List<WatchlistEntry> = emptyList(),
    val favorites: List<FavoriteEntry> = emptyList(),
    val watchHistory: List<WatchHistoryEntry> = emptyList(),
    val continueWatching: List<WatchHistoryEntry> = emptyList()
)

class MyListViewModel(
    private val userDataRepository: UserDataRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val isSignedIn: Boolean = currentUserId.isNotBlank()

    // Guests have no personal lists; the screens show a sign-in prompt instead.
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

    val uiState: StateFlow<UiState<MyListData>> = combine(
        watchlistFlow,
        favoritesFlow,
        historyFlow
    ) { watchlist, favorites, history ->
        UiState.Success(
            MyListData(
                watchlist = watchlist,
                favorites = favorites,
                watchHistory = history,
                continueWatching = history.filter { !it.completed && it.positionMs > 0L }
            )
        ) as UiState<MyListData>
    }.catch { error ->
        val root = unwrapFirestoreError(error)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load your lists"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun removeFromWatchlist(animeId: String) {
        if (!isSignedIn) {
            _feedbackMessage.value = "Sign in to use your list"
            return
        }
        viewModelScope.launch {
            userDataRepository.removeFromWatchlist(currentUserId, animeId)
                .onSuccess { _feedbackMessage.value = "Removed from Watchlist" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to remove" }
        }
    }

    fun removeFavorite(animeId: String) {
        if (!isSignedIn) {
            _feedbackMessage.value = "Sign in to use your list"
            return
        }
        viewModelScope.launch {
            userDataRepository.removeFavorite(currentUserId, animeId)
                .onSuccess { _feedbackMessage.value = "Removed from Favorites" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to remove" }
        }
    }

    fun deleteHistoryEntry(historyId: String) {
        if (!isSignedIn) {
            _feedbackMessage.value = "Sign in to use your list"
            return
        }
        viewModelScope.launch {
            userDataRepository.deleteWatchHistoryEntry(currentUserId, historyId)
                .onSuccess { _feedbackMessage.value = "History entry removed" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to remove" }
        }
    }

    fun clearHistory() {
        if (!isSignedIn) {
            _feedbackMessage.value = "Sign in to use your list"
            return
        }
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
