package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.Episode
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.data.remote.CatalogRepository
import com.example.data.remote.unwrapFirestoreError
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibrarySort(val label: String) {
    LATEST("Latest"),
    POPULAR("Popular"),
    RATING("Top Rated"),
    TITLE("A–Z")
}

data class LibraryUiState(
    val animeList: List<Anime> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val selectedGenreId: String? = null,
    val selectedStatus: String? = null,
    val sort: LibrarySort = LibrarySort.LATEST,
    val isInitialLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null
)

class LibraryViewModel(
    private val catalogRepository: CatalogRepository,
    initialGenreId: String? = null
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryUiState(selectedGenreId = initialGenreId))
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    val latestEpisodesState: StateFlow<UiState<List<Episode>>> =
        catalogRepository.observeLatestEpisodes(40L)
            .map<List<Episode>, UiState<List<Episode>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load latest episodes"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private var lastDocumentSnapshot: DocumentSnapshot? = null
    private val allLoadedAnime = mutableListOf<Anime>()

    init {
        observeGenres()
        loadInitialPage()
    }

    private fun observeGenres() {
        viewModelScope.launch {
            catalogRepository.observeGenres()
                .catch { error -> unwrapFirestoreError(error) }
                .collect { genres ->
                    _state.update { it.copy(genres = genres) }
                }
        }
    }

    fun loadInitialPage() {
        viewModelScope.launch {
            _state.update { it.copy(isInitialLoading = true, errorMessage = null) }
            lastDocumentSnapshot = null
            allLoadedAnime.clear()
            catalogRepository.loadAnimePage(pageSize = 20L, lastSnapshot = null)
                .onSuccess { page ->
                    allLoadedAnime.addAll(page.items)
                    lastDocumentSnapshot = page.lastSnapshot
                    _state.update {
                        it.copy(
                            animeList = applyFiltersAndSort(allLoadedAnime, it),
                            isInitialLoading = false,
                            hasMore = page.hasMore
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isInitialLoading = false,
                            errorMessage = err.localizedMessage ?: "Unable to load anime library"
                        )
                    }
                }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.isLoadingMore || current.isInitialLoading || !current.hasMore) return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            catalogRepository.loadAnimePage(pageSize = 20L, lastSnapshot = lastDocumentSnapshot)
                .onSuccess { page ->
                    val existingIds = allLoadedAnime.map { it.id }.toHashSet()
                    val fresh = page.items.filter { it.id !in existingIds }
                    allLoadedAnime.addAll(fresh)
                    lastDocumentSnapshot = page.lastSnapshot
                    _state.update {
                        it.copy(
                            animeList = applyFiltersAndSort(allLoadedAnime, it),
                            isLoadingMore = false,
                            hasMore = page.hasMore
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = err.localizedMessage ?: "Failed to load more anime"
                        )
                    }
                }
        }
    }

    fun selectGenre(genreId: String?) {
        _state.update { current ->
            val updated = current.copy(selectedGenreId = genreId)
            updated.copy(animeList = applyFiltersAndSort(allLoadedAnime, updated))
        }
    }

    fun selectStatus(status: String?) {
        _state.update { current ->
            val updated = current.copy(selectedStatus = status)
            updated.copy(animeList = applyFiltersAndSort(allLoadedAnime, updated))
        }
    }

    fun selectSort(sort: LibrarySort) {
        _state.update { current ->
            val updated = current.copy(sort = sort)
            updated.copy(animeList = applyFiltersAndSort(allLoadedAnime, updated))
        }
    }

    private fun applyFiltersAndSort(source: List<Anime>, state: LibraryUiState): List<Anime> {
        val selectedGenre = state.genres.firstOrNull { it.id == state.selectedGenreId }
        val filtered = source.filter { anime ->
            val matchesGenre = state.selectedGenreId == null ||
                anime.genreIds.any { it.equals(state.selectedGenreId, ignoreCase = true) } ||
                (selectedGenre != null && anime.genreNames.any { it.equals(selectedGenre.name, ignoreCase = true) })
            val matchesStatus = state.selectedStatus == null ||
                anime.status.equals(state.selectedStatus, ignoreCase = true)
            matchesGenre && matchesStatus
        }
        return when (state.sort) {
            LibrarySort.LATEST -> filtered.sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }
            LibrarySort.POPULAR -> filtered.sortedByDescending { it.popularityScore }
            LibrarySort.RATING -> filtered.sortedByDescending { it.rating }
            LibrarySort.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
    }
}
