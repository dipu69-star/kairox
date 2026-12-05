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
import com.example.ui.components.GalleryEncodeResult
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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

    // Bumped by retry(): flatMapLatest re-collects the snapshot flows, so
    // the error state's Retry button genuinely restarts them (previously
    // the terminated flows never recovered and Retry was a no-op).
    private val refreshTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<ProfileSettingsData>> = refreshTrigger.flatMapLatest {
        combine(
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
        }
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

    private val _savingProfile = MutableStateFlow(false)
    val savingProfile: StateFlow<Boolean> = _savingProfile.asStateFlow()

    /**
     * Saves the Edit Profile form. Reports through [onDone] so the screen
     * can navigate back on success and stay (with the error shown) on
     * failure — the result is never faked.
     */
    fun saveProfileDetails(
        displayName: String,
        bio: String,
        photoUrl: String,
        bannerUrl: String,
        accentKey: String,
        photoData: String = "",
        bannerData: String = "",
        onDone: (Boolean) -> Unit
    ) {
        if (!isSignedIn) {
            _message.value = "Sign in to edit your profile"
            onDone(false)
            return
        }
        if (displayName.isBlank()) {
            _message.value = "Display name cannot be empty"
            onDone(false)
            return
        }
        if (_savingProfile.value) return
        viewModelScope.launch {
            _savingProfile.value = true
            userDataRepository.updateProfileDetails(
                userId = currentUserId,
                displayName = displayName,
                bio = bio,
                photoUrl = photoUrl,
                bannerUrl = bannerUrl,
                accentKey = accentKey,
                photoData = photoData,
                bannerData = bannerData
            ).onSuccess {
                _message.value = "Profile saved"
                _savingProfile.value = false
                onDone(true)
            }.onFailure {
                _message.value = it.localizedMessage ?: "Failed to save profile"
                _savingProfile.value = false
                onDone(false)
            }
        }
    }

    /**
     * Saves a gallery photo picked from the Profile header (1.7.3;
     * failure reporting split 1.7.4). The pick arrives as a typed
     * [GalleryEncodeResult]: a decode failure shows its own specific
     * message and nothing is written, while a Firestore failure shows a
     * DIFFERENT message ("could not be saved") so the two failure kinds
     * can never be confused in a user report again. A null result is a
     * defensive fallback and is never faked as a success.
     */
    fun savePickedProfilePhoto(result: GalleryEncodeResult?) {
        if (!isSignedIn) {
            _message.value = "Sign in to change your profile photo"
            return
        }
        when (result) {
            is GalleryEncodeResult.Failure -> {
                _message.value = result.message
                return
            }
            is GalleryEncodeResult.Success -> Unit
            null -> {
                _message.value = "Could not use that photo — please try a different one"
                return
            }
        }
        val encoded = (result as GalleryEncodeResult.Success).encoded
        if (encoded.isBlank()) {
            _message.value = "Could not use that photo — please try a different one"
            return
        }
        if (_savingProfile.value) return
        viewModelScope.launch {
            _savingProfile.value = true
            userDataRepository.updateProfilePhoto(currentUserId, encoded)
                .onSuccess { _message.value = "Profile photo updated" }
                .onFailure {
                    _message.value =
                        "Your photo could not be saved — check your connection and try again"
                }
            _savingProfile.value = false
        }
    }

    /** Removes the gallery/URL profile photo, back to the initial avatar. */
    fun removeProfilePhoto() {
        if (!isSignedIn) {
            _message.value = "Sign in to change your profile photo"
            return
        }
        if (_savingProfile.value) return
        viewModelScope.launch {
            _savingProfile.value = true
            userDataRepository.updateProfilePhoto(currentUserId, null)
                .onSuccess { _message.value = "Profile photo removed" }
                .onFailure {
                    _message.value =
                        "Your photo could not be removed — check your connection and try again"
                }
            _savingProfile.value = false
        }
    }

    /** One-shot retry for the error state: restarts the profile/list flows. */
    fun retry() {
        refreshTrigger.value += 1
    }

    /**
     * Accent colour (1.5.1): local-only preference — it is a device-level
     * display choice, so unlike quality/subtitle/theme it is not synced to
     * the user doc. MainActivity observes the same preferences flow and
     * re-themes the whole app live when this value lands.
     */
    fun updateAccentColor(argb: Long) {
        viewModelScope.launch {
            preferencesDataStore.setAccentColorArgb(argb)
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
