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
import com.andreas.repbook.core.designsystem.PreviewData
import com.andreas.repbook.core.designsystem.RepbookCard
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.ScreenHeader
import com.andreas.repbook.core.designsystem.ScreenList
import com.andreas.repbook.core.designsystem.SectionHeading
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.navigation.appViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Read-only screen, so the ViewModel only loads the program. */
class ExtraViewModel(programId: String, programRepository: ProgramRepository) : ViewModel() {
    val program: StateFlow<Program?> = programRepository.observeProgram(programId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun ExtraRoute(programId: String, extraIndex: Int, onBack: () -> Unit) {
    val viewModel = appViewModel { ExtraViewModel(programId, it.programRepository) }
    val program by viewModel.program.collectAsStateWithLifecycle()
    program?.let { ExtraScreen(it, extraIndex, onBack) }
}

@Composable
fun ExtraScreen(program: Program, extraIndex: Int, onBack: () -> Unit) {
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
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(row.name, style = RepbookTheme.type.bodyBold, modifier = Modifier.weight(1f))
                            Text(
                                row.detail,
                                style = RepbookTheme.type.secondary.copy(fontSize = RepbookTheme.type.button.fontSize),
                                color = RepbookTheme.colors.muted,
                                textAlign = TextAlign.End,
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
    RepbookTheme { ExtraScreen(PreviewData.program, 0, onBack = {}) }
}
