package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.FavoriteEntry
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.remote.CatalogRepository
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

data class ProfileSettingsData(
    val profile: UserProfile? = null,
    val watchlistCount: Int = 0,
    val favoritesCount: Int = 0,
    val watchedCount: Int = 0,
    val preferences: LocalPreferences = LocalPreferences(),
    val appSettings: AppSettings? = null
)

class ProfileSettingsViewModel(
    private val userDataRepository: UserDataRepository,
    private val catalogRepository: CatalogRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val currentUserId: String
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val appSettingsFlow = MutableStateFlow<AppSettings?>(null)

    init {
        viewModelScope.launch {
            catalogRepository.getPublicAppSettings().onSuccess { appSettingsFlow.value = it }
        }
    }

    // Guests have no cloud profile or lists; local preferences still apply.
    private val isSignedIn: Boolean = currentUserId.isNotBlank()
    private val profileFlow = if (isSignedIn) {
        userDataRepository.observeUserProfile(currentUserId)
    } else {
        flowOf<UserProfile?>(null)
    }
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

    val uiState: StateFlow<UiState<ProfileSettingsData>> = combine(
        profileFlow,
        watchlistFlow,
        favoritesFlow,
        historyFlow,
        preferencesDataStore.preferencesFlow
    ) { profile, watchlist, favorites, history, prefs ->
        UiState.Success(
            ProfileSettingsData(
                profile = profile,
                watchlistCount = watchlist.size,
                favoritesCount = favorites.size,
                watchedCount = history.size,
                preferences = prefs,
                appSettings = appSettingsFlow.value
            )
        ) as UiState<ProfileSettingsData>
    }.catch { error ->
        val root = unwrapFirestoreError(error)
        emit(UiState.Error(root.localizedMessage ?: "Failed to load profile"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun updateDisplayName(newName: String) {
        if (!isSignedIn) {
            _message.value = "Sign in to edit your profile"
            return
        }
        val clean = newName.trim()
        if (clean.isEmpty()) {
            _message.value = "Display name cannot be empty"
            return
        }
        viewModelScope.launch {
            userDataRepository.updateDisplayName(currentUserId, clean)
                .onSuccess { _message.value = "Profile name updated" }
                .onFailure { _message.value = it.localizedMessage ?: "Failed to update name" }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesDataStore.setThemeMode(mode)
            val current = (uiState.value as? UiState.Success)?.data?.preferences ?: LocalPreferences()
            if (isSignedIn) {
                userDataRepository.syncUserPreferences(
                    userId = currentUserId,
                    preferredQuality = current.preferredQuality,
                    preferredSubtitleLang = current.preferredSubtitleLang,
                    autoPlayNext = current.autoPlayNext,
                    themeMode = mode.serialized
                )
            }
        }
    }

    fun updatePreferredQuality(quality: String) {
        viewModelScope.launch {
            preferencesDataStore.setPreferredQuality(quality)
            val current = (uiState.value as? UiState.Success)?.data?.preferences ?: LocalPreferences()
            if (isSignedIn) {
                userDataRepository.syncUserPreferences(
                    userId = currentUserId,
                    preferredQuality = quality,
                    preferredSubtitleLang = current.preferredSubtitleLang,
                    autoPlayNext = current.autoPlayNext,
                    themeMode = current.themeMode.serialized
                )
            }
        }
    }

    fun updatePreferredSubtitleLang(lang: String) {
        viewModelScope.launch {
            preferencesDataStore.setPreferredSubtitleLang(lang)
            val current = (uiState.value as? UiState.Success)?.data?.preferences ?: LocalPreferences()
            if (isSignedIn) {
                userDataRepository.syncUserPreferences(
                    userId = currentUserId,
                    preferredQuality = current.preferredQuality,
                    preferredSubtitleLang = lang,
                    autoPlayNext = current.autoPlayNext,
                    themeMode = current.themeMode.serialized
                )
            }
        }
    }

    fun updateAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setAutoPlayNext(enabled)
            val current = (uiState.value as? UiState.Success)?.data?.preferences ?: LocalPreferences()
            if (isSignedIn) {
                userDataRepository.syncUserPreferences(
                    userId = currentUserId,
                    preferredQuality = current.preferredQuality,
                    preferredSubtitleLang = current.preferredSubtitleLang,
                    autoPlayNext = enabled,
                    themeMode = current.themeMode.serialized
                )
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
