package com.andreas.repbook.feature.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.SettingsRepository
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.model.Day
import com.andreas.repbook.core.model.LastTime
import com.andreas.repbook.core.model.LoggedExercise
import com.andreas.repbook.core.model.Workout
import com.andreas.repbook.core.model.WorkoutMath
import com.andreas.repbook.core.timer.RestTimer
import com.andreas.repbook.core.util.Parse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WorkoutUiState(
    val isLoading: Boolean = true,
    /** Null when no workout is in progress. */
    val workout: WorkoutUi? = null,
    /** When the rest ends (epoch ms), or null when the rest bar is hidden. */
    val restEndsAt: Long? = null,
    val keepScreenOn: Boolean = true,
    val shouldAskForNotifications: Boolean = false,
    /** The exercise whose swap chips are open. */
    val swapOpenFor: Long? = null,
    val confirmingDiscard: Boolean = false,
    val showNothingLogged: Boolean = false,
)

/** Everything the workout screen shows, already worked out. */
data class WorkoutUi(
    /** The workout's database id. A new workout gets a new id. */
    val id: Long,
    val programId: String,
    val programName: String,
    val dayName: String,
    val title: String,
    val subtitle: String,
    val color: String,
    val startedAt: Long,
    val doneSets: Int,
    val totalSets: Int,
    val exercises: List<ExerciseUi>,
)

data class ExerciseUi(
    val id: Long,
    val number: Int,
    /** Local name if there is one, else the planned name. */
    val title: String,
    /** English name (when the title is the local name) and the note. */
    val subtitle: String,
    val group: String,
    val plannedName: String,
    val plannedLocalName: String,
    val targetSets: Int,
    val optionalSets: Int,
    val targetReps: String,
    val restSeconds: Int,
    /** The alternative in use, or null. */
    val swappedTo: String?,
    val alternatives: List<String>,
    val lastTime: LastTime?,
    val isComplete: Boolean,
    val sets: List<SetUi>,
)

data class SetUi(
    val id: Long,
    val setIndex: Int,
    val isOptional: Boolean,
    val weightKg: Double?,
    val reps: Int?,
    val done: Boolean,
    /** Shown as placeholder text and used by tick-to-fill. */
    val weightHint: Double?,
    val repsHint: Int?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val programRepository: ProgramRepository,
    private val settingsRepository: SettingsRepository,
    private val restTimer: RestTimer,
) : ViewModel() {

    /** Screen-only state that is not stored in the database. */
    private data class LocalState(
        val swapOpenFor: Long? = null,
        val confirmingDiscard: Boolean = false,
        val showNothingLogged: Boolean = false,
    )

    private val localState = MutableStateFlow(LocalState())

    /** Database writes run one after the other, so fast typing is saved in order. */
    private val writeLock = Mutex()

    private val workoutUi: Flow<WorkoutUi?> = workoutRepository.observeActive().flatMapLatest { workout ->
        if (workout == null) {
            flowOf(null)
        } else {
            programRepository.observeProgram(workout.programId)
                .map { program -> program?.days?.getOrNull(workout.dayIndex) }
                .distinctUntilChanged()
                .mapLatest { day -> buildWorkoutUi(workout, day) }
        }
    }

    val uiState: StateFlow<WorkoutUiState> = combine(
        workoutUi,
        settingsRepository.settings,
        localState,
    ) { workout, settings, local ->
        WorkoutUiState(
            isLoading = false,
            workout = workout,
            restEndsAt = settings.restTimerEndsAt,
            keepScreenOn = settings.keepScreenOn,
            shouldAskForNotifications = !settings.askedForNotifications,
            swapOpenFor = local.swapOpenFor,
            confirmingDiscard = local.confirmingDiscard,
            showNothingLogged = local.showNothingLogged,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutUiState())

    /**
     * Combines the logged rows with the program day (for group, note and alternatives)
     * and with "last time" for each exercise.
     */
    private suspend fun buildWorkoutUi(workout: Workout, day: Day?): WorkoutUi {
        val (done, total) = WorkoutMath.progress(workout)
        return WorkoutUi(
            id = workout.id,
            programId = workout.programId,
            programName = workout.programName,
            dayName = workout.dayName,
            title = day?.title?.ifEmpty { null } ?: workout.dayName,
            subtitle = day?.subtitle ?: workout.dayTitle,
            color = workout.dayColor,
            startedAt = workout.startedAt,
            doneSets = done,
            totalSets = total,
            exercises = workout.exercises.map { exercise -> buildExerciseUi(exercise, day) },
        )
    }

    private suspend fun buildExerciseUi(exercise: LoggedExercise, day: Day?): ExerciseUi {
        // The program exercise at the same position, if the program still matches.
        val planned = day?.exercises?.getOrNull(exercise.position)?.takeIf { it.name == exercise.plannedName }
        val localName = planned?.local ?: ""
        val lastTime = workoutRepository.lastTime(exercise.performedName)
        val title = localName.ifEmpty { exercise.plannedName }
        val subtitle = listOfNotNull(
            exercise.plannedName.takeIf { localName.isNotEmpty() && localName != exercise.plannedName },
            planned?.note?.ifEmpty { null },
        ).joinToString(" · ")

        return ExerciseUi(
            id = exercise.id,
            number = exercise.position + 1,
            title = title,
            subtitle = subtitle,
            group = planned?.group ?: "",
            plannedName = exercise.plannedName,
            plannedLocalName = localName,
            targetSets = exercise.targetSets,
            optionalSets = exercise.optionalSets,
            targetReps = exercise.targetReps,
            restSeconds = exercise.restSeconds,
            swappedTo = exercise.performedName.takeIf { exercise.isSwapped },
            alternatives = planned?.alternatives ?: emptyList(),
            lastTime = lastTime,
            isComplete = WorkoutMath.isComplete(exercise),
            sets = exercise.sets.map { set ->
                val last = lastTime?.sets?.getOrNull(set.setIndex)
                SetUi(
                    id = set.id,
                    setIndex = set.setIndex,
                    isOptional = set.isOptional,
                    weightKg = set.weightKg,
                    reps = set.reps,
                    done = set.done,
                    weightHint = last?.weightKg,
                    repsHint = last?.reps ?: WorkoutMath.repsHintFromTarget(exercise.targetReps),
                )
            },
        )
    }

    // ---- Logging sets ----

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch { writeLock.withLock { block() } }
    }

    fun onWeightChange(setId: Long, text: String) = write { workoutRepository.updateWeight(setId, Parse.weight(text)) }

    fun onRepsChange(setId: Long, text: String) = write { workoutRepository.updateReps(setId, Parse.reps(text)) }

    /** Ticking a set: fills empty fields from the hints and starts the rest timer. */
    fun onToggleDone(set: SetUi, exercise: ExerciseUi) {
        localState.update { it.copy(showNothingLogged = false) }
        write {
            workoutRepository.toggleDone(set.id, set.weightHint, set.repsHint)
            if (!set.done) restTimer.start(exercise.restSeconds)
        }
    }

    fun onNotificationsAsked() {
        viewModelScope.launch { settingsRepository.setAskedForNotifications() }
    }

    // ---- Swapping exercises ----

    fun onToggleSwap(exerciseId: Long) =
        localState.update { it.copy(swapOpenFor = if (it.swapOpenFor == exerciseId) null else exerciseId) }

    /** [alternative] null means the planned exercise. */
    fun onChooseExercise(exercise: ExerciseUi, alternative: String?) {
        localState.update { it.copy(swapOpenFor = null) }
        write { workoutRepository.chooseExercise(exercise.id, exercise.plannedName, exercise.plannedLocalName, alternative) }
    }

    // ---- Rest timer ----

    fun onAddRest() = write { restTimer.addSeconds(15) }

    fun onStopRest() = write { restTimer.stop() }

    // ---- Finish and discard ----

    fun onFinish(onFinished: () -> Unit) {
        viewModelScope.launch {
            val result = writeLock.withLock { workoutRepository.finish() }
            when (result) {
                WorkoutRepository.FinishResult.FINISHED -> {
                    restTimer.stop()
                    onFinished()
                }
                WorkoutRepository.FinishResult.NOTHING_LOGGED -> localState.update { it.copy(showNothingLogged = true) }
                WorkoutRepository.FinishResult.NO_ACTIVE_WORKOUT -> Unit
            }
        }
    }

    fun onRequestDiscard() = localState.update { it.copy(confirmingDiscard = true) }

    fun onCancelDiscard() = localState.update { it.copy(confirmingDiscard = false) }

    fun onConfirmDiscard(onDiscarded: () -> Unit) {
        viewModelScope.launch {
            writeLock.withLock { workoutRepository.discard() }
            restTimer.stop()
            localState.update { LocalState() }
            onDiscarded()
        }
    }
}
