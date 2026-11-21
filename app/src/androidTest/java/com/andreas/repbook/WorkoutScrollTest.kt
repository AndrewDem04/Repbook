package com.andreas.repbook

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.feature.workout.ExerciseUi
import com.andreas.repbook.feature.workout.SetUi
import com.andreas.repbook.feature.workout.WorkoutActions
import com.andreas.repbook.feature.workout.WorkoutScreen
import com.andreas.repbook.feature.workout.WorkoutUi
import com.andreas.repbook.feature.workout.WorkoutUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A new workout opens at the top, even if the previous one was scrolled to the bottom. */
@RunWith(AndroidJUnit4::class)
class WorkoutScrollTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun newWorkoutStartsAtTheTop() {
        var uiState by mutableStateOf(WorkoutUiState(isLoading = false, workout = workout(id = 1)))
        compose.setContent {
            RepbookTheme { WorkoutScreen(uiState, WorkoutActions()) }
        }

        // Scroll the first workout down to the Finish button, as you do when you finish.
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Finish workout"))
        compose.onNodeWithText("DAY 1").assertDoesNotExist()

        // Start a new workout: the list is back at the top.
        uiState = WorkoutUiState(isLoading = false, workout = workout(id = 2))
        compose.waitForIdle()
        compose.onNodeWithText("DAY 1").assertExists()
    }

    private fun workout(id: Long) = WorkoutUi(
        id = id, programId = "p", programName = "Program", dayName = "Day 1", title = "Chest", subtitle = "",
        color = "#ff6b4a", startedAt = 0L, doneSets = 0, totalSets = 30,
        exercises = (1..10).map { number ->
            // Ids differ per workout, like real database rows.
            val exerciseId = id * 100 + number
            ExerciseUi(
                id = exerciseId, number = number, title = "Exercise $number", subtitle = "", group = "",
                plannedName = "Exercise $number", plannedLocalName = "", targetSets = 3, optionalSets = 0,
                targetReps = "10", restSeconds = 90, swappedTo = null, alternatives = emptyList(),
                lastTime = null, isComplete = false,
                sets = (0..2).map { SetUi(exerciseId * 10 + it, it, false, null, null, false, null, 10) },
            )
        },
    )
}
