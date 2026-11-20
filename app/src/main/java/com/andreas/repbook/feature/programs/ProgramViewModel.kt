package com.andreas.repbook.feature.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.model.Workout
import com.andreas.repbook.core.programs.ProgramParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProgramUiState(
    val isLoading: Boolean = true,
    /** Null when loaded but not found (for example, just deleted). */
    val program: Program? = null,
    /** When each day was last finished: day index → epoch ms. */
    val lastFinished: Map<Int, Long> = emptyMap(),
    val activeWorkout: Workout? = null,
    val confirmingDelete: Boolean = false,
    /** Day the user tapped while another workout is in progress; shows the dialog. */
    val pendingStartDay: Int? = null,
)

class ProgramViewModel(
    private val programId: String,
    private val programRepository: ProgramRepository,
    private val workoutRepository: WorkoutRepository,
) : ViewModel() {

    private val confirmingDelete = MutableStateFlow(false)
    private val pendingStartDay = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<ProgramUiState> = combine(
        programRepository.observeProgram(programId),
        workoutRepository.observeLastFinishedPerDay(programId),
        workoutRepository.observeActive(),
        confirmingDelete,
        pendingStartDay,
    ) { program, lastFinished, active, confirming, pending ->
        ProgramUiState(false, program, lastFinished, active, confirming, pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramUiState())

    /**
     * Tapping a day. Opens the workout if this day is already in progress, asks first if
     * another day is in progress, otherwise starts the day.
     */
    fun onDayClick(dayIndex: Int, openWorkout: () -> Unit) {
        val active = uiState.value.activeWorkout
        when {
            active == null -> startDay(dayIndex, openWorkout)
            active.programId == programId && active.dayIndex == dayIndex -> openWorkout()
            else -> pendingStartDay.value = dayIndex
        }
    }

    /** "Discard and start Day N" in the dialog. */
    fun confirmStart(openWorkout: () -> Unit) {
        val dayIndex = pendingStartDay.value ?: return
        pendingStartDay.value = null
        startDay(dayIndex, openWorkout)
    }

    /** "Keep current" in the dialog. */
    fun cancelStart() {
        pendingStartDay.value = null
    }

    private fun startDay(dayIndex: Int, openWorkout: () -> Unit) {
        val program = uiState.value.program ?: return
        viewModelScope.launch {
            workoutRepository.start(program, dayIndex) // also discards any other workout
            openWorkout()
        }
    }

    fun requestDelete() = confirmingDelete.update { true }

    fun cancelDelete() = confirmingDelete.update { false }

    /** Deletes the program. A workout of this program in progress is discarded, like the web app does. */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            if (uiState.value.activeWorkout?.programId == programId) workoutRepository.discard()
            programRepository.delete(programId)
            onDeleted()
        }
    }

    /** The program as a JSON file, for sharing. */
    fun programJson(): String? = uiState.value.program?.let(ProgramParser::toJson)
}
