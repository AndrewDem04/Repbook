package com.andreas.repbook.feature.workout

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.andreas.repbook.R
import com.andreas.repbook.core.designsystem.BackLink
import com.andreas.repbook.core.designsystem.ButtonStyle
import com.andreas.repbook.core.designsystem.ConfirmCard
import com.andreas.repbook.core.designsystem.EmptyState
import com.andreas.repbook.core.designsystem.MessageBanner
import com.andreas.repbook.core.designsystem.MessageKind
import com.andreas.repbook.core.designsystem.RepbookButton
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.SectionHeading
import com.andreas.repbook.core.designsystem.hexColor
import com.andreas.repbook.core.util.Format
import com.andreas.repbook.navigation.appViewModel

@Composable
fun WorkoutRoute(
    onBackToProgram: (programId: String) -> Unit,
    onFinished: () -> Unit,
    onDiscarded: () -> Unit,
) {
    val viewModel = appViewModel {
        WorkoutViewModel(it.workoutRepository, it.programRepository, it.settingsRepository, it.restTimer)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep the screen on during the workout (setting, on by default).
    val view = LocalView.current
    DisposableEffect(uiState.keepScreenOn) {
        view.keepScreenOn = uiState.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // Ask for notification permission (Android 13+) the first time a set is ticked.
    // The app works without it; the rest timer just can't notify in the background.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askForNotificationsOnce() {
        if (!uiState.shouldAskForNotifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        viewModel.onNotificationsAsked()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    WorkoutScreen(
        uiState = uiState,
        actions = WorkoutActions(
            onBackToProgram = { uiState.workout?.let { onBackToProgram(it.programId) } },
            onWeightChange = { set, text -> viewModel.onWeightChange(set.id, text) },
            onRepsChange = { set, text -> viewModel.onRepsChange(set.id, text) },
            onToggleDone = { set, exercise ->
                if (!set.done) askForNotificationsOnce()
                viewModel.onToggleDone(set, exercise)
            },
            onToggleSwap = viewModel::onToggleSwap,
            onChooseExercise = viewModel::onChooseExercise,
            onAddRest = viewModel::onAddRest,
            onStopRest = viewModel::onStopRest,
            onFinish = { viewModel.onFinish(onFinished) },
            onRequestDiscard = viewModel::onRequestDiscard,
            onCancelDiscard = viewModel::onCancelDiscard,
            onConfirmDiscard = { viewModel.onConfirmDiscard(onDiscarded) },
        ),
    )
}

/** Everything the user can do on the workout screen. */
class WorkoutActions(
    val onBackToProgram: () -> Unit = {},
    val onWeightChange: (SetUi, String) -> Unit = { _, _ -> },
    val onRepsChange: (SetUi, String) -> Unit = { _, _ -> },
    val onToggleDone: (SetUi, ExerciseUi) -> Unit = { _, _ -> },
    val onToggleSwap: (exerciseId: Long) -> Unit = {},
    val onChooseExercise: (ExerciseUi, alternative: String?) -> Unit = { _, _ -> },
    val onAddRest: () -> Unit = {},
    val onStopRest: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onRequestDiscard: () -> Unit = {},
    val onCancelDiscard: () -> Unit = {},
    val onConfirmDiscard: () -> Unit = {},
)

@Composable
fun WorkoutScreen(uiState: WorkoutUiState, actions: WorkoutActions) {
    val workout = uiState.workout
    if (workout == null) {
        if (!uiState.isLoading) {
            Box(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
                EmptyState(stringResource(R.string.tab_workout), stringResource(R.string.no_workout))
            }
        }
        return
    }
    val dayColor = hexColor(workout.color)

    // One scroll position per workout. All workouts share the same screen, and its saved state can
    // outlive a finished workout; without the key, a new workout could open where the last one
    // was scrolled to (at the bottom, by the Finish button) instead of at the top.
    val listState = key(workout.id) { rememberLazyListState() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Extra room at the bottom so the rest bar never covers the last buttons.
            contentPadding = PaddingValues(bottom = if (uiState.restEndsAt != null) 110.dp else 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { WorkoutBand(workout, dayColor, actions.onBackToProgram) }

            var previousGroup = ""
            workout.exercises.forEach { exercise ->
                if (exercise.group.isNotEmpty() && exercise.group != previousGroup) {
                    previousGroup = exercise.group
                    item(key = "group-${exercise.id}") {
                        SectionHeading(exercise.group, color = dayColor, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
                item(key = exercise.id) {
                    ExerciseCard(
                        exercise = exercise,
                        dayColor = dayColor,
                        swapOpen = uiState.swapOpenFor == exercise.id,
                        onWeightChange = actions.onWeightChange,
                        onRepsChange = actions.onRepsChange,
                        onToggleDone = { set -> actions.onToggleDone(set, exercise) },
                        onToggleSwap = { actions.onToggleSwap(exercise.id) },
                        onChooseExercise = { actions.onChooseExercise(exercise, it) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item { FinishAndDiscard(uiState, dayColor, actions, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) }
        }

        AnimatedVisibility(
            visible = uiState.restEndsAt != null,
            enter = slideInVertically { it * 2 },
            exit = slideOutVertically { it * 2 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            uiState.restEndsAt?.let { RestBar(it, actions.onAddRest, actions.onStopRest) }
        }
    }
}

/** The colored header: back link, "DAY 1", title, subtitle and progress. Runs under the status bar. */
@Composable
private fun WorkoutBand(workout: WorkoutUi, dayColor: Color, onBack: () -> Unit) {
    val progress by animateFloatAsState(
        targetValue = if (workout.totalSets == 0) 0f else workout.doneSets.toFloat() / workout.totalSets,
        label = "progress",
    )
    val onBand = Color.White
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(dayColor)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
    ) {
        BackLink(stringResource(R.string.back_to, workout.programName), onBack, color = onBand.copy(alpha = 0.9f))
        Text(workout.dayName.uppercase(), style = RepbookTheme.type.eyebrow, color = onBand.copy(alpha = 0.85f))
        Text(workout.title, style = RepbookTheme.type.bandTitle, color = onBand, modifier = Modifier.padding(top = 4.dp))
        if (workout.subtitle.isNotEmpty()) {
            Text(workout.subtitle, style = RepbookTheme.type.body, color = onBand.copy(alpha = 0.9f), modifier = Modifier.padding(top = 4.dp))
        }
        Box(
            Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(onBand.copy(alpha = 0.3f)),
        ) {
            Box(Modifier.fillMaxWidth(progress).height(8.dp).clip(RoundedCornerShape(99.dp)).background(onBand))
        }
        Text(
            stringResource(R.string.progress_text, workout.doneSets, workout.totalSets, Format.time(workout.startedAt)),
            style = RepbookTheme.type.secondary,
            color = onBand.copy(alpha = 0.9f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun FinishAndDiscard(uiState: WorkoutUiState, dayColor: Color, actions: WorkoutActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RepbookButton(stringResource(R.string.finish_workout), actions.onFinish, style = ButtonStyle.Primary, color = dayColor, wide = true)
        if (uiState.confirmingDiscard) {
            ConfirmCard(
                question = stringResource(R.string.discard_question),
                detail = stringResource(R.string.discard_detail),
                confirmText = stringResource(R.string.discard),
                cancelText = stringResource(R.string.keep_going),
                onConfirm = actions.onConfirmDiscard,
                onCancel = actions.onCancelDiscard,
            )
        } else {
            RepbookButton(stringResource(R.string.discard_workout), actions.onRequestDiscard, style = ButtonStyle.Ghost, wide = true)
        }
        if (uiState.showNothingLogged) {
            MessageBanner(MessageKind.Error, AnnotatedString(stringResource(R.string.nothing_logged)))
        }
    }
}

// ---- Previews ----

private val previewWorkout = WorkoutUi(
    id = 1, programId = "p", programName = "3-Day Aesthetic Split", dayName = "Day 1",
    title = "Στήθος · Τρικέφαλοι · Ώμοι", subtitle = "Chest · Triceps · Shoulders", color = "#ff6b4a",
    startedAt = 1_763_050_000_000L, doneSets = 2, totalSets = 25,
    exercises = listOf(
        ExerciseUi(
            id = 1, number = 1, title = "Ανοίγματα", subtitle = "Flyes", group = "Chest",
            plannedName = "Flyes", plannedLocalName = "Ανοίγματα", targetSets = 2, optionalSets = 1, targetReps = "10",
            restSeconds = 90, swappedTo = "Pec deck", alternatives = listOf("Pec deck", "Cable crossover"),
            lastTime = null, isComplete = false,
            sets = listOf(
                SetUi(1, 0, false, 14.0, 10, true, 14.0, 10),
                SetUi(2, 1, false, null, null, false, 14.0, 10),
                SetUi(3, 2, true, null, null, false, null, 10),
            ),
        ),
    ),
)

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WorkoutScreenPreview() {
    RepbookTheme {
        WorkoutScreen(
            uiState = WorkoutUiState(isLoading = false, workout = previewWorkout, restEndsAt = System.currentTimeMillis() + 84_000),
            actions = WorkoutActions(),
        )
    }
}
