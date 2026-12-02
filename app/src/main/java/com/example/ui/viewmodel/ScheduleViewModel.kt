package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.UiState
import com.example.data.remote.AiringEntry
import com.example.data.remote.AniListScheduleRepository
import com.example.data.remote.CatalogRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Schedule: published ongoing anime that have a weekly air day set in the
 * admin panel. Day filtering itself happens in the screen (airDay uses the
 * panel convention 0 = Sunday .. 6 = Saturday).
 */
class ScheduleViewModel(
    catalogRepository: CatalogRepository
) : ViewModel() {

    val scheduleState: StateFlow<UiState<List<Anime>>> =
        catalogRepository.observePublishedAnime(200L)
            .map<List<Anime>, UiState<List<Anime>>> { anime ->
                UiState.Success(
                    anime.filter {
                        it.status.equals("ongoing", ignoreCase = true) && it.airDay != null
                    }
                )
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load the schedule"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = UiState.Loading
            )

    // ---- Live schedule (AniList, fetched at runtime) ----

    private val _liveState =
        MutableStateFlow<UiState<List<AiringEntry>>>(UiState.Loading)
    val liveState: StateFlow<UiState<List<AiringEntry>>> = _liveState.asStateFlow()

    /** Day offset from today (0 = today) currently shown in the Live tab. */
    var liveDayOffset: Int = 0
        private set

    private var liveJob: Job? = null

    init {
        loadLiveDay(0)
    }

    fun selectLiveDay(offset: Int) {
        if (offset == liveDayOffset && _liveState.value is UiState.Success) return
        loadLiveDay(offset)
    }

    fun retryLive() {
        loadLiveDay(liveDayOffset)
    }

    private fun loadLiveDay(offset: Int) {
        liveDayOffset = offset
        liveJob?.cancel()
        _liveState.value = UiState.Loading
        val (startSec, endSec) = AniListScheduleRepository.localDayRangeEpochSeconds(offset)
        liveJob = viewModelScope.launch {
            AniListScheduleRepository.fetchAiringForRange(startSec, endSec)
                .onSuccess { entries -> _liveState.value = UiState.Success(entries) }
                .onFailure { error ->
                    _liveState.value = UiState.Error(
                        error.localizedMessage ?: "Failed to load the live schedule"
                    )
                }
        }
    }
}
