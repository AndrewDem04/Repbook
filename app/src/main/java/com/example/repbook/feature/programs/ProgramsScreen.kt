package com.example.repbook.feature.programs

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.repbook.R
import com.example.repbook.core.designsystem.ButtonStyle
import com.example.repbook.core.designsystem.DayCard
import com.example.repbook.core.designsystem.PreviewData
import com.example.repbook.core.designsystem.RepbookButton
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.designsystem.ResumeCard
import com.example.repbook.core.designsystem.ScreenHeader
import com.example.repbook.core.designsystem.ScreenList
import com.example.repbook.core.designsystem.hexColor
import com.example.repbook.core.model.Workout
import com.example.repbook.navigation.appViewModel

/** Connects [ProgramsScreen] to its ViewModel. */
@Composable
fun ProgramsRoute(
    onOpenProgram: (String) -> Unit,
    onResume: () -> Unit,
    onAddProgram: () -> Unit,
) {
    val viewModel = appViewModel { ProgramsViewModel(it.programRepository, it.workoutRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProgramsScreen(uiState, onOpenProgram, onResume, onAddProgram)
}

@Composable
fun ProgramsScreen(
    uiState: ProgramsUiState,
    onOpenProgram: (String) -> Unit,
    onResume: () -> Unit,
    onAddProgram: () -> Unit,
) {
    ScreenList {
        item {
            ScreenHeader(
                eyebrow = stringResource(R.string.programs_eyebrow),
                title = stringResource(R.string.programs_title),
                subtitle = stringResource(R.string.programs_subtitle),
            )
        }
        uiState.activeWorkout?.let { workout ->
            item { WorkoutResumeCard(workout, onResume) }
        }
        items(uiState.programs, key = { it.id }) { program ->
            val count = uiState.workoutCounts[program.id] ?: 0
            val meta = buildList {
                add(pluralStringResource(R.plurals.program_days, program.days.size, program.days.size))
                if (program.author.isNotEmpty()) add(stringResource(R.string.program_by, program.author))
                if (count > 0) add(pluralStringResource(R.plurals.program_workouts_logged, count, count))
            }.joinToString(" · ")
            DayCard(
                title = program.name,
                meta = meta,
                action = stringResource(R.string.program_open),
                color = hexColor(program.days.firstOrNull()?.color ?: ""),
                onClick = { onOpenProgram(program.id) },
            )
        }
        item {
            RepbookButton(
                text = stringResource(R.string.programs_add),
                onClick = onAddProgram,
                style = ButtonStyle.Ghost,
                wide = true,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** The "Workout in progress · Resume" card, shared by the Programs and Program screens. */
@Composable
fun WorkoutResumeCard(workout: Workout, onResume: () -> Unit) {
    ResumeCard(
        title = stringResource(R.string.resume_title),
        detail = listOf(workout.dayName, workout.dayTitle).filter { it.isNotEmpty() }.joinToString(" · "),
        color = hexColor(workout.dayColor),
        onResume = onResume,
    )
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProgramsScreenPreview() {
    RepbookTheme {
        ProgramsScreen(
            uiState = ProgramsUiState(
                programs = listOf(PreviewData.program),
                workoutCounts = mapOf(PreviewData.program.id to 12),
                activeWorkout = PreviewData.activeWorkout,
            ),
            onOpenProgram = {},
            onResume = {},
            onAddProgram = {},
        )
    }
}
