package com.andreas.repbook.feature.extras

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.R
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.designsystem.PreviewData
import com.andreas.repbook.core.designsystem.RepbookCard
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.ScreenHeader
import com.andreas.repbook.core.designsystem.ScreenList
import com.andreas.repbook.core.designsystem.SectionHeading
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.model.exerciseKey
import com.andreas.repbook.feature.workout.DoneToggle
import com.andreas.repbook.navigation.appViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Loads the program and today's ticks; ticking a row logs it in History straight away. */
class ExtraViewModel(
    programId: String,
    private val extraIndex: Int,
    programRepository: ProgramRepository,
    private val workoutRepository: WorkoutRepository,
) : ViewModel() {
    val program: StateFlow<Program?> = programRepository.observeProgram(programId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Keys ([exerciseKey]) of the rows ticked today. */
    val ticked: StateFlow<Set<String>> = workoutRepository.observeExtraTicks(programId, extraIndex)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onToggle(itemName: String) {
        val program = program.value ?: return
        viewModelScope.launch { workoutRepository.toggleExtraItem(program, extraIndex, itemName) }
    }
}

@Composable
fun ExtraRoute(programId: String, extraIndex: Int, onBack: () -> Unit) {
    val viewModel = appViewModel { ExtraViewModel(programId, extraIndex, it.programRepository, it.workoutRepository) }
    val program by viewModel.program.collectAsStateWithLifecycle()
    val ticked by viewModel.ticked.collectAsStateWithLifecycle()
    program?.let { ExtraScreen(it, extraIndex, ticked, viewModel::onToggle, onBack) }
}

@Composable
fun ExtraScreen(
    program: Program,
    extraIndex: Int,
    ticked: Set<String>,
    onToggle: (itemName: String) -> Unit,
    onBack: () -> Unit,
) {
    val extra = program.extras.getOrNull(extraIndex) ?: return
    ScreenList {
        item {
            ScreenHeader(
                title = extra.title,
                subtitle = extra.subtitle,
                backLabel = stringResource(R.string.back_to, program.name),
                onBack = onBack,
            )
        }
        extra.groups.forEach { group ->
            item { SectionHeading(group.name) }
            item {
                RepbookCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
                    group.items.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(color = RepbookTheme.colors.line)
                        val done = exerciseKey(row.name) in ticked
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(row.name, style = RepbookTheme.type.bodyBold, modifier = Modifier.weight(1f))
                            Text(
                                row.detail,
                                style = RepbookTheme.type.secondary.copy(fontSize = RepbookTheme.type.button.fontSize),
                                color = RepbookTheme.colors.muted,
                                textAlign = TextAlign.End,
                            )
                            DoneToggle(
                                done = done,
                                description = stringResource(
                                    R.string.cd_extra_row,
                                    row.name,
                                    stringResource(if (done) R.string.cd_done else R.string.cd_not_done),
                                ),
                                onClick = { onToggle(row.name) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExtraScreenPreview() {
    RepbookTheme { ExtraScreen(PreviewData.program, 0, ticked = setOf("cable crunch"), onToggle = {}, onBack = {}) }
}
