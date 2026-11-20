package com.andreas.repbook.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.model.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Newest first. */
    val workouts: List<Workout> = emptyList(),
    val expandedIds: Set<Long> = emptySet(),
    /** The workout whose delete confirmation is showing. */
    val confirmingDeleteId: Long? = null,
)

class HistoryViewModel(private val workoutRepository: WorkoutRepository) : ViewModel() {

    private val expandedIds = MutableStateFlow(emptySet<Long>())
    private val confirmingDeleteId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        workoutRepository.observeFinished(),
        expandedIds,
        confirmingDeleteId,
    ) { workouts, expanded, confirming ->
        HistoryUiState(isLoading = false, workouts = workouts, expandedIds = expanded, confirmingDeleteId = confirming)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun onToggleExpanded(id: Long) = expandedIds.update { if (id in it) it - id else it + id }

    fun onRequestDelete(id: Long) = confirmingDeleteId.update { id }

    fun onCancelDelete() = confirmingDeleteId.update { null }

    fun onConfirmDelete() {
        val id = confirmingDeleteId.value ?: return
        confirmingDeleteId.value = null
        viewModelScope.launch { workoutRepository.delete(id) }
    }
}
