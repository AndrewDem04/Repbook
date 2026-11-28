package com.andreas.repbook.feature.history

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.andreas.repbook.R
import com.andreas.repbook.core.designsystem.ConfirmCard
import com.andreas.repbook.core.designsystem.EmptyState
import com.andreas.repbook.core.designsystem.MessageBanner
import com.andreas.repbook.core.designsystem.MessageKind
import com.andreas.repbook.core.designsystem.PreviewData
import com.andreas.repbook.core.designsystem.RepbookCard
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.ScreenHeader
import com.andreas.repbook.core.designsystem.ScreenList
import com.andreas.repbook.core.designsystem.hexColor
import com.andreas.repbook.core.designsystem.htmlString
import com.andreas.repbook.core.model.Workout
import com.andreas.repbook.core.model.WorkoutMath
import com.andreas.repbook.core.util.Format
import com.andreas.repbook.navigation.appViewModel

@Composable
fun HistoryRoute(justSaved: Boolean) {
    val viewModel = appViewModel { HistoryViewModel(it.workoutRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        uiState = uiState,
        justSaved = justSaved,
        onToggleExpanded = viewModel::onToggleExpanded,
        onRequestDelete = viewModel::onRequestDelete,
        onCancelDelete = viewModel::onCancelDelete,
        onConfirmDelete = viewModel::onConfirmDelete,
    )
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    justSaved: Boolean,
    onToggleExpanded: (Long) -> Unit,
    onRequestDelete: (Long) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    ScreenList {
        item {
            ScreenHeader(
                eyebrow = stringResource(R.string.history_eyebrow),
                title = stringResource(R.string.history_title),
            )
        }
        if (justSaved) {
            item { MessageBanner(MessageKind.Ok, htmlString(R.string.workout_saved)) }
        }
        if (!uiState.isLoading && uiState.workouts.isEmpty()) {
            item { EmptyState(stringResource(R.string.history_empty_title), stringResource(R.string.history_empty_text)) }
        }
        items(uiState.workouts, key = { it.id }) { workout ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HistoryCard(
                    workout = workout,
                    expanded = workout.id in uiState.expandedIds,
                    onToggle = { onToggleExpanded(workout.id) },
                    onDelete = { onRequestDelete(workout.id) },
                )
                if (uiState.confirmingDeleteId == workout.id) {
                    ConfirmCard(
                        question = stringResource(R.string.delete_workout_question),
                        detail = stringResource(R.string.delete_workout_detail),
                        confirmText = stringResource(R.string.delete),
                        cancelText = stringResource(R.string.keep_it),
                        onConfirm = onConfirmDelete,
                        onCancel = onCancelDelete,
                    )
                }
            }
        }
    }
}

/** A finished workout. Tap to see its sets; long-press or the menu to delete it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryCard(workout: Workout, expanded: Boolean, onToggle: () -> Unit, onDelete: () -> Unit) {
    val colors = RepbookTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    val meta = listOfNotNull(
        workout.finishedAt?.let(Format::shortDate),
        workout.programName,
        WorkoutMath.durationMinutes(workout)?.let { stringResource(R.string.history_minutes, it) },
    ).joinToString(" · ")

    RepbookCard(contentPadding = PaddingValues(0.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .combinedClickable(onClick = onToggle, onLongClick = { menuOpen = true })
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
        ) {
            Box(Modifier.size(width = 10.dp, height = 36.dp).background(hexColor(workout.dayColor), RoundedCornerShape(6.dp)))
            Column(Modifier.weight(1f)) {
                Text(
                    listOf(workout.dayName, workout.dayTitle).filter { it.isNotEmpty() }.joinToString(" · "),
                    style = RepbookTheme.type.bodyBold,
                )
                Text(meta, style = RepbookTheme.type.secondary, color = colors.muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (workout.isExtra) {
                    val count = workout.exercises.size
                    Text(pluralStringResource(R.plurals.extra_count, count, count), style = RepbookTheme.type.label, color = colors.muted)
                } else {
                    Text(
                        stringResource(R.string.history_volume, Format.volume(WorkoutMath.volumeKg(workout))),
                        style = RepbookTheme.type.number.copy(fontSize = RepbookTheme.type.button.fontSize),
                        textAlign = TextAlign.End,
                    )
                    val sets = WorkoutMath.setCount(workout)
                    Text(pluralStringResource(R.plurals.set_count, sets, sets), style = RepbookTheme.type.label, color = colors.muted)
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.cd_workout_menu), tint = colors.muted)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete_workout), color = colors.danger) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
        if (expanded) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                HorizontalDivider(color = colors.line)
                workout.exercises.forEachIndexed { index, exercise ->
                    if (index > 0) HorizontalDivider(color = colors.line)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(exercise.displayName, style = RepbookTheme.type.body, modifier = Modifier.weight(1f))
                        if (!workout.isExtra) Text(
                            exercise.sets.joinToString("  ") { Format.set(it.weightKg, it.reps) },
                            style = RepbookTheme.type.numberSmall,
                            color = colors.muted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HistoryScreenPreview() {
    RepbookTheme {
        HistoryScreen(
            uiState = HistoryUiState(isLoading = false, workouts = listOf(PreviewData.finishedWorkout), expandedIds = setOf(1)),
            justSaved = true,
            onToggleExpanded = {}, onRequestDelete = {}, onCancelDelete = {}, onConfirmDelete = {},
        )
    }
}

@Preview(name = "Empty", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Composable
private fun HistoryEmptyPreview() {
    RepbookTheme {
        HistoryScreen(HistoryUiState(isLoading = false), false, {}, {}, {}, {})
    }
}
