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

enum class DiscoverSort(val label: String) {
    RELEVANCE("Relevance"),
    POPULAR("Most Popular"),
    RATING("Top Rated"),
    NEWEST("Newest"),
    TITLE("A–Z")
}

data class SearchData(
    val query: String = "",
    val selectedGenreName: String? = null,
    val selectedStatus: String? = null,
    val selectedType: String? = null,
    val minRating: Double = 0.0,
    val selectedYear: Long? = null,
    val selectedLetter: Char? = null,
    val sort: DiscoverSort = DiscoverSort.RELEVANCE,
    val results: List<Anime> = emptyList(),
    val suggestions: List<Anime> = emptyList(),
    val trendingTitles: List<Anime> = emptyList(),
    val availableYears: List<Long> = emptyList(),
    val availableTypes: List<String> = emptyList(),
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
    private val _selectedStatus = MutableStateFlow<String?>(null)
    private val _selectedType = MutableStateFlow<String?>(null)
    private val _minRating = MutableStateFlow(0.0)
    private val _selectedYear = MutableStateFlow<Long?>(null)
    private val _selectedLetter = MutableStateFlow<Char?>(null)
    private val _sort = MutableStateFlow(DiscoverSort.RELEVANCE)

    private data class FilterState(
        val genreName: String?,
        val status: String?,
        val type: String?,
        val minRating: Double,
        val year: Long?,
        val letter: Char?,
        val sort: DiscoverSort
    )

    private val filterState = combine(
        _selectedGenreName, _selectedStatus, _selectedType, _minRating,
        _selectedYear, _selectedLetter, _sort
    ) { values: Array<Any?> ->
        FilterState(
            genreName = values[0] as String?,
            status = values[1] as String?,
            type = values[2] as String?,
            minRating = values[3] as Double,
            year = values[4] as Long?,
            letter = values[5] as Char?,
            sort = values[6] as DiscoverSort
        )
    }

    val uiState: StateFlow<UiState<SearchData>> = combine(
        catalogRepository.observePublishedAnime(400L),
        catalogRepository.observeGenres(),
        preferencesDataStore.preferencesFlow,
        _query,
        filterState
    ) { allAnime, genres, prefs, q, filters ->
        val cleanQ = q.trim()
        val filtered = allAnime.filter { anime ->
            val matchesText = cleanQ.isBlank() ||
                anime.title.contains(cleanQ, ignoreCase = true) ||
                anime.alternateTitle.contains(cleanQ, ignoreCase = true) ||
                anime.synopsis.contains(cleanQ, ignoreCase = true) ||
                anime.genreNames.any { it.contains(cleanQ, ignoreCase = true) }
            val matchesGenre = filters.genreName == null ||
                anime.genreNames.any { it.equals(filters.genreName, ignoreCase = true) }
            val matchesStatus = filters.status == null ||
                anime.status.equals(filters.status, ignoreCase = true)
            val matchesType = filters.type == null ||
                anime.type.equals(filters.type, ignoreCase = true)
            val matchesRating = anime.rating >= filters.minRating
            val matchesYear = filters.year == null || anime.releaseYear == filters.year
            val matchesLetter = filters.letter == null ||
                anime.title.trimStart().firstOrNull()
                    ?.uppercaseChar() == filters.letter
            matchesText && matchesGenre && matchesStatus && matchesType &&
                matchesRating && matchesYear && matchesLetter
        }
        val sorted = when (filters.sort) {
            DiscoverSort.RELEVANCE -> filtered
            DiscoverSort.POPULAR -> filtered.sortedByDescending { it.popularityScore }
            DiscoverSort.RATING -> filtered.sortedByDescending { it.rating }
            DiscoverSort.NEWEST -> filtered.sortedByDescending {
                (it.createdAt ?: it.updatedAt)?.seconds ?: 0L
            }
            DiscoverSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
        val suggestions = if (cleanQ.isBlank()) {
            emptyList()
        } else {
            allAnime.filter { anime ->
                anime.title.contains(cleanQ, ignoreCase = true) ||
                    anime.alternateTitle.contains(cleanQ, ignoreCase = true)
            }.sortedByDescending { it.popularityScore }.take(6)
        }
        UiState.Success(
            SearchData(
                query = q,
                selectedGenreName = filters.genreName,
                selectedStatus = filters.status,
                selectedType = filters.type,
                minRating = filters.minRating,
                selectedYear = filters.year,
                selectedLetter = filters.letter,
                sort = filters.sort,
                results = sorted,
                suggestions = suggestions,
                trendingTitles = allAnime
                    .sortedByDescending { it.popularityScore }
                    .take(10),
                availableYears = allAnime.map { it.releaseYear }
                    .filter { it > 0L }
                    .distinct()
                    .sortedDescending(),
                availableTypes = allAnime.map { it.type }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted(),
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

    fun selectStatusFilter(status: String?) {
        _selectedStatus.value = if (_selectedStatus.value == status) null else status
    }

    fun selectTypeFilter(type: String?) {
        _selectedType.value = if (_selectedType.value == type) null else type
    }

    fun selectMinRating(rating: Double) {
        _minRating.value = if (_minRating.value == rating) 0.0 else rating
    }

    fun selectYearFilter(year: Long?) {
        _selectedYear.value = if (_selectedYear.value == year) null else year
    }

    fun selectLetter(letter: Char?) {
        _selectedLetter.value = if (_selectedLetter.value == letter) null else letter
    }

    fun selectSort(sort: DiscoverSort) {
        _sort.value = sort
    }

    fun clearFilters() {
        _selectedGenreName.value = null
        _selectedStatus.value = null
        _selectedType.value = null
        _minRating.value = 0.0
        _selectedYear.value = null
        _selectedLetter.value = null
        _sort.value = DiscoverSort.RELEVANCE
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            preferencesDataStore.clearRecentSearches()
        }
    }
}
