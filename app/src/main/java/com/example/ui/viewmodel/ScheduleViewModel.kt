package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Anime
import com.example.data.model.UiState
import com.example.data.remote.CatalogRepository
import com.example.data.remote.unwrapFirestoreError
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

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
}
