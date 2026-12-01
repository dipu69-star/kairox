package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.Anime
import com.example.data.model.Genre
import com.example.data.model.UiState
import com.example.data.remote.CatalogRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchData(
    val query: String = "",
    val selectedGenreName: String? = null,
    val results: List<Anime> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val totalCatalogSize: Int = 0
)

class SearchViewModel(
    private val catalogRepository: CatalogRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedGenreName = MutableStateFlow<String?>(null)

    val uiState: StateFlow<UiState<SearchData>> = combine(
        catalogRepository.observePublishedAnime(100L),
        catalogRepository.observeGenres(),
        preferencesDataStore.preferencesFlow,
        _query,
        _selectedGenreName
    ) { allAnime, genres, prefs, q, genreName ->
        val cleanQ = q.trim()
        val filtered = allAnime.filter { anime ->
            val matchesText = cleanQ.isBlank() ||
                anime.title.contains(cleanQ, ignoreCase = true) ||
                anime.alternateTitle.contains(cleanQ, ignoreCase = true) ||
                anime.synopsis.contains(cleanQ, ignoreCase = true) ||
                anime.genreNames.any { it.contains(cleanQ, ignoreCase = true) }
            val matchesGenre = genreName == null ||
                anime.genreNames.any { it.equals(genreName, ignoreCase = true) }
            matchesText && matchesGenre
        }
        UiState.Success(
            SearchData(
                query = q,
                selectedGenreName = genreName,
                results = filtered,
                genres = genres,
                recentSearches = prefs.recentSearches,
                totalCatalogSize = allAnime.size
            )
        ) as UiState<SearchData>
    }.catch { error ->
        val root = unwrapFirestoreError(error)
        emit(UiState.Error(root.localizedMessage ?: "Search failed"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
    }

    fun submitQuery(query: String) {
        _query.value = query
        if (query.isNotBlank()) {
            viewModelScope.launch {
                preferencesDataStore.addRecentSearch(query)
            }
        }
    }

    fun selectGenreFilter(genreName: String?) {
        _selectedGenreName.value = if (_selectedGenreName.value == genreName) null else genreName
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            preferencesDataStore.clearRecentSearches()
        }
    }
}
