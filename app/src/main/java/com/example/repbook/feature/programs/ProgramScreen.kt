package com.example.repbook.feature.programs

import android.content.res.Configuration
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.repbook.R
import com.example.repbook.core.designsystem.ButtonRow
import com.example.repbook.core.designsystem.ButtonStyle
import com.example.repbook.core.designsystem.ConfirmCard
import com.example.repbook.core.designsystem.DayCard
import com.example.repbook.core.designsystem.PreviewData
import com.example.repbook.core.designsystem.RepbookButton
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.designsystem.ScreenHeader
import com.example.repbook.core.designsystem.ScreenList
import com.example.repbook.core.designsystem.SectionHeading
import com.example.repbook.core.designsystem.hexColor
import com.example.repbook.core.util.Files
import com.example.repbook.core.util.Format
import com.example.repbook.navigation.appViewModel

@Composable
fun ProgramRoute(
    programId: String,
    onBack: () -> Unit,
    onOpenWorkout: () -> Unit,
    onOpenExtra: (Int) -> Unit,
    onDeleted: () -> Unit,
) {
    val viewModel = appViewModel { ProgramViewModel(programId, it.programRepository, it.workoutRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ProgramScreen(
        uiState = uiState,
        onBack = onBack,
        onDayClick = { viewModel.onDayClick(it, onOpenWorkout) },
        onResume = onOpenWorkout,
        onOpenExtra = onOpenExtra,
        onShare = {
            val program = uiState.program ?: return@ProgramScreen
            viewModel.programJson()?.let { Files.shareJson(context, Files.jsonFileName(program.name), it) }
        },
        onCopyJson = { viewModel.programJson()?.let { Files.copyToClipboard(context, "Program", it) } },
        onRequestDelete = viewModel::requestDelete,
        onCancelDelete = viewModel::cancelDelete,
        onConfirmDelete = { viewModel.delete(onDeleted) },
        onConfirmStart = { viewModel.confirmStart(onOpenWorkout) },
        onCancelStart = viewModel::cancelStart,
    )
}

@Composable
fun ProgramScreen(
    uiState: ProgramUiState,
    onBack: () -> Unit,
    onDayClick: (Int) -> Unit,
    onResume: () -> Unit,
    onOpenExtra: (Int) -> Unit,
    onShare: () -> Unit,
    onCopyJson: () -> Unit,
    onRequestDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onConfirmStart: () -> Unit,
    onCancelStart: () -> Unit,
) {
    val program = uiState.program ?: return

    ScreenList {
        item {
            ScreenHeader(
                title = program.name,
                subtitle = program.description,
                backLabel = stringResource(R.string.programs_back),
                onBack = onBack,
            )
        }
        uiState.activeWorkout?.let { workout -> item { WorkoutResumeCard(workout, onResume) } }

        item { SectionHeading(stringResource(R.string.training_days)) }
        itemsIndexed(program.days) { index, day ->
            val meta = buildString {
                if (day.subtitle.isNotEmpty()) append(day.subtitle).append('\n')
                append(pluralStringResource(R.plurals.exercise_count, day.exercises.size, day.exercises.size))
                append(" · ")
                append(pluralStringResource(R.plurals.set_count, day.baseSetCount, day.baseSetCount))
                uiState.lastFinished[index]?.let { append(" · ").append(stringResource(R.string.day_last, Format.shortDate(it))) }
            }
            DayCard(
                number = index + 1,
                title = day.title.ifEmpty { day.name },
                meta = meta,
                action = stringResource(R.string.start),
                color = hexColor(day.color),
                onClick = { onDayClick(index) },
            )
        }

        if (program.extras.isNotEmpty()) {
            item { SectionHeading(stringResource(R.string.extras)) }
            itemsIndexed(program.extras) { index, extra ->
                DayCard(
                    title = extra.title,
                    meta = extra.subtitle,
                    action = stringResource(R.string.view),
                    color = RepbookTheme.colors.muted,
                    onClick = { onOpenExtra(index) },
                )
            }
        }

        item { SectionHeading(stringResource(R.string.share)) }
        item {
            ButtonRow {
                RepbookButton(stringResource(R.string.share_program), onShare)
                RepbookButton(stringResource(R.string.copy_json), onCopyJson)
                if (!program.isBundled && !uiState.confirmingDelete) {
                    RepbookButton(stringResource(R.string.delete_program), onRequestDelete, style = ButtonStyle.Ghost)
                }
            }
        }
        if (uiState.confirmingDelete) {
            item {
                ConfirmCard(
                    question = stringResource(R.string.delete_program_question, program.name),
                    detail = stringResource(R.string.delete_program_detail),
                    confirmText = stringResource(R.string.delete),
                    cancelText = stringResource(R.string.keep_it),
                    onConfirm = onConfirmDelete,
                    onCancel = onCancelDelete,
                )
            }
        }
    }

    val pendingDay = uiState.pendingStartDay?.let { program.days.getOrNull(it) }
    if (pendingDay != null) {
        AlertDialog(
            onDismissRequest = onCancelStart,
            title = { Text(stringResource(R.string.already_in_progress_title)) },
            text = {
                Text(stringResource(R.string.already_in_progress_detail, uiState.activeWorkout?.dayName ?: "", pendingDay.name))
            },
            confirmButton = {
                TextButton(onClick = onConfirmStart) {
                    Text(stringResource(R.string.discard_and_start, pendingDay.name), color = RepbookTheme.colors.danger)
                }
            },
            dismissButton = { TextButton(onClick = onCancelStart) { Text(stringResource(R.string.keep_current)) } },
        )
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProgramScreenPreview() {
    RepbookTheme {
        ProgramScreen(
            uiState = ProgramUiState(isLoading = false, program = PreviewData.program, lastFinished = mapOf(0 to 1_763_050_000_000L)),
            onBack = {}, onDayClick = {}, onResume = {}, onOpenExtra = {}, onShare = {}, onCopyJson = {},
            onRequestDelete = {}, onCancelDelete = {}, onConfirmDelete = {}, onConfirmStart = {}, onCancelStart = {},
        )
    }
}
