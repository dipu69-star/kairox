package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.EpisodeComment
import com.example.data.model.SubtitleTrack
import com.example.data.model.VideoAsset
import com.example.data.remote.CatalogRepository
import com.example.data.remote.CommunityRepository
import com.example.data.remote.UserDataRepository
import com.example.data.remote.unwrapFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val isLoading: Boolean = true,
    val anime: Anime? = null,
    val episode: Episode? = null,
    val videoAssets: List<VideoAsset> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val siblingEpisodes: List<Episode> = emptyList(),
    val previousEpisode: Episode? = null,
    val nextEpisode: Episode? = null,
    val resumePositionMs: Long = 0L,
    val autoPlayNext: Boolean = true,
    val preferredQuality: String = "Auto",
    val preferredSubtitleLang: String = "off",
    val activeStreamUrl: String = "",
    val errorMessage: String? = null,
    // Episode comments (1.4.7): the opinion thread of the CURRENT episode;
    // reset and re-observed on every episode switch.
    val episodeComments: List<EpisodeComment> = emptyList(),
    val commentsLoading: Boolean = false,
    val commentsError: String? = null,
    val likedEpisodeCommentIds: Set<String> = emptySet(),
    val sendingComment: Boolean = false,
    val commentError: String? = null,
    val isAdmin: Boolean = false
)

class PlayerViewModel(
    private val catalogRepository: CatalogRepository,
    private val userDataRepository: UserDataRepository,
    private val communityRepository: CommunityRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    val currentUserId: String,
    private val animeId: String,
    initialEpisodeId: String,
    private val explicitStartPositionMs: Long = -1L
) : ViewModel() {

    val isSignedIn: Boolean get() = currentUserId.isNotBlank()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var currentEpisodeId: String = initialEpisodeId

    private var commentsJob: Job? = null
    private var likedCommentsJob: Job? = null

    init {
        if (isSignedIn) {
            viewModelScope.launch {
                _state.update { it.copy(isAdmin = communityRepository.isAdmin(currentUserId)) }
            }
        }
        loadEpisode(initialEpisodeId, explicitStartPositionMs)
    }

    fun loadEpisode(episodeId: String, startPositionOverrideMs: Long = -1L) {
        currentEpisodeId = episodeId
        observeCommentsFor(episodeId)
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }

            val prefs = preferencesDataStore.preferencesFlow.firstOrNull()
            val anime = catalogRepository.observeAnimeById(animeId)
                .catch { error -> unwrapFirestoreError(error); emit(null) }
                .firstOrNull()

            val episodeResult = catalogRepository.getEpisodeById(episodeId)
            val episode = episodeResult.getOrNull()
            if (episode == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = episodeResult.exceptionOrNull()?.localizedMessage
                            ?: "Episode could not be loaded."
                    )
                }
                return@launch
            }

            val assets = catalogRepository.getVideoAssetsForEpisode(episodeId).getOrDefault(emptyList())
            val subtitles = catalogRepository.getSubtitlesForEpisode(episodeId).getOrDefault(emptyList())
            val siblings = catalogRepository.loadEpisodesPageForAnime(
                animeId = animeId,
                seasonId = episode.seasonId.takeIf { it.isNotBlank() },
                pageSize = 100L
            ).getOrNull()?.items.orEmpty()
                .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))

            val currentIdx = siblings.indexOfFirst { it.id == episodeId }
            val prevEp = if (currentIdx > 0) siblings[currentIdx - 1] else null
            val nextEp = if (currentIdx in 0 until siblings.lastIndex) siblings[currentIdx + 1] else null

            val savedResumeMs = if (startPositionOverrideMs >= 0L) {
                startPositionOverrideMs
            } else if (currentUserId.isBlank()) {
                // Guests watch without saved progress.
                0L
            } else {
                userDataRepository.getWatchProgressForEpisode(currentUserId, episodeId)
            }

            val bestAssetUrl = assets.firstOrNull {
                it.qualityLabel.equals(prefs?.preferredQuality, ignoreCase = true)
            }?.bestUrl ?: assets.firstOrNull()?.bestUrl ?: ""

            val streamUrl = episode.bestStreamUrl.ifBlank { bestAssetUrl }

            if (streamUrl.isBlank()) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        anime = anime,
                        episode = episode,
                        videoAssets = assets,
                        subtitles = subtitles,
                        siblingEpisodes = siblings,
                        previousEpisode = prevEp,
                        nextEpisode = nextEp,
                        errorMessage = "No playable HLS or video stream URL found for this episode."
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    isLoading = false,
                    anime = anime,
                    episode = episode,
                    videoAssets = assets,
                    subtitles = subtitles,
                    siblingEpisodes = siblings,
                    previousEpisode = prevEp,
                    nextEpisode = nextEp,
                    resumePositionMs = savedResumeMs,
                    autoPlayNext = prefs?.autoPlayNext ?: true,
                    preferredQuality = prefs?.preferredQuality ?: "Auto",
                    preferredSubtitleLang = prefs?.preferredSubtitleLang ?: "off",
                    activeStreamUrl = streamUrl,
                    errorMessage = null
                )
            }
        }
    }

    fun selectVideoAssetStream(asset: VideoAsset) {
        val url = asset.bestUrl
        if (url.isNotBlank()) {
            _state.update { it.copy(activeStreamUrl = url) }
        }
    }

    fun savePlaybackProgress(positionMs: Long, durationMs: Long) {
        // Progress is only recorded for signed-in users; skip silently for guests.
        if (currentUserId.isBlank()) return
        val current = _state.value
        val ep = current.episode ?: return
        if (durationMs <= 0L && positionMs <= 0L) return
        viewModelScope.launch {
            userDataRepository.upsertWatchProgress(
                userId = currentUserId,
                anime = current.anime,
                episode = ep,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    fun retry() {
        loadEpisode(currentEpisodeId)
    }

    // ---------------------------------------------------------------
    // Episode comments (1.4.7)
    // ---------------------------------------------------------------

    /**
     * (Re)starts the comment observation for [episodeId]: the thread and
     * the liked-id set are reset first, so switching episodes never shows
     * the previous episode's comments. Guests get the same live read
     * (episode comments are public); only the liked set stays empty.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCommentsFor(episodeId: String) {
        commentsJob?.cancel()
        likedCommentsJob?.cancel()
        _state.update {
            it.copy(
                episodeComments = emptyList(),
                commentsLoading = true,
                commentsError = null,
                likedEpisodeCommentIds = emptySet(),
                commentError = null
            )
        }
        commentsJob = viewModelScope.launch {
            communityRepository.observeEpisodeComments(episodeId)
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    _state.update {
                        it.copy(
                            commentsLoading = false,
                            commentsError = unwrapped.localizedMessage
                                ?: "Comments could not be loaded."
                        )
                    }
                }
                .collect { comments ->
                    _state.update {
                        it.copy(
                            episodeComments = comments,
                            commentsLoading = false,
                            commentsError = null
                        )
                    }
                }
        }
        likedCommentsJob = viewModelScope.launch {
            _state.map { s -> s.episodeComments.map { c -> c.id } }
                .distinctUntilChanged()
                .flatMapLatest { ids ->
                    communityRepository.observeLikedEpisodeComments(episodeId, currentUserId, ids)
                }
                .collect { liked ->
                    _state.update { it.copy(likedEpisodeCommentIds = liked) }
                }
        }
    }

    fun retryComments() {
        observeCommentsFor(currentEpisodeId)
    }

    fun postEpisodeComment(body: String) {
        if (!isSignedIn || body.isBlank() || _state.value.sendingComment) return
        val episodeId = currentEpisodeId
        viewModelScope.launch {
            _state.update { it.copy(sendingComment = true, commentError = null) }
            val result = communityRepository.addEpisodeComment(episodeId, currentUserId, body)
            val failure = result.exceptionOrNull()
            _state.update {
                it.copy(
                    sendingComment = false,
                    commentError = when {
                        failure == null -> null
                        (failure as? FirebaseFirestoreException)?.code ==
                            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                            "Couldn't post — your account isn't allowed to comment."
                        else -> "Couldn't post your comment. Check your connection and try again."
                    }
                )
            }
        }
    }

    fun toggleEpisodeCommentLike(comment: EpisodeComment) {
        if (!isSignedIn) return
        viewModelScope.launch {
            communityRepository.toggleEpisodeCommentLike(
                currentEpisodeId,
                comment.id,
                currentUserId
            )
        }
    }

    fun deleteEpisodeComment(comment: EpisodeComment) {
        viewModelScope.launch {
            communityRepository.deleteEpisodeComment(currentEpisodeId, comment.id)
        }
    }
}
