package com.andreas.repbook.feature.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.model.Workout
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProgramsUiState(
    val programs: List<Program> = emptyList(),
    /** Finished workouts per program id. */
    val workoutCounts: Map<String, Int> = emptyMap(),
    val activeWorkout: Workout? = null,
)

class ProgramsViewModel(
    programRepository: ProgramRepository,
    workoutRepository: WorkoutRepository,
) : ViewModel() {

    val uiState: StateFlow<ProgramsUiState> = combine(
        programRepository.observePrograms(),
        workoutRepository.observeWorkoutCounts(),
        workoutRepository.observeActive(),
    ) { programs, counts, active ->
        ProgramsUiState(programs, counts, active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramsUiState())
}
