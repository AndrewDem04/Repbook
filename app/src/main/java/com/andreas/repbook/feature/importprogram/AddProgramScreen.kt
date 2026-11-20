package com.andreas.repbook.feature.importprogram

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.andreas.repbook.R
import com.andreas.repbook.core.designsystem.ButtonRow
import com.andreas.repbook.core.designsystem.ButtonStyle
import com.andreas.repbook.core.designsystem.MessageBanner
import com.andreas.repbook.core.designsystem.MessageKind
import com.andreas.repbook.core.designsystem.PasteCard
import com.andreas.repbook.core.designsystem.boldThen
import com.andreas.repbook.core.designsystem.RepbookButton
import com.andreas.repbook.core.designsystem.RepbookCard
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.ScreenHeader
import com.andreas.repbook.core.designsystem.ScreenList
import com.andreas.repbook.core.designsystem.htmlString
import com.andreas.repbook.core.util.Files
import com.andreas.repbook.navigation.appViewModel

@Composable
fun AddProgramRoute(onBack: () -> Unit, onAdded: (programId: String) -> Unit) {
    val viewModel = appViewModel { AddProgramViewModel(it.programRepository) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileRead(Files.readText(context, uri), onAdded)
    }
    AddProgramScreen(
        uiState = uiState,
        onBack = onBack,
        onChooseFile = { pickFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        onTextChange = viewModel::onTextChange,
        onAdd = { viewModel.onAdd(onAdded) },
        onLoadExample = viewModel::onLoadExample,
    )
}

@Composable
fun AddProgramScreen(
    uiState: AddProgramUiState,
    onBack: () -> Unit,
    onChooseFile: () -> Unit,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit,
    onLoadExample: () -> Unit,
) {
    ScreenList {
        item {
            ScreenHeader(
                title = stringResource(R.string.add_program_title),
                subtitle = stringResource(R.string.add_program_subtitle),
                backLabel = stringResource(R.string.back_to, stringResource(R.string.back)),
                onBack = onBack,
            )
        }
        item { RepbookButton(stringResource(R.string.choose_json_file), onChooseFile, style = ButtonStyle.Ghost, wide = true) }
        item {
            PasteCard(
                label = stringResource(R.string.paste_json_label),
                text = uiState.text,
                placeholder = "{ \"name\": \"My Program\", \"days\": [ ... ] }",
                onTextChange = onTextChange,
            ) {
                ButtonRow(Modifier.padding(top = 10.dp)) {
                    RepbookButton(stringResource(R.string.add_program), onAdd, style = ButtonStyle.Primary)
                    RepbookButton(stringResource(R.string.load_example), onLoadExample)
                }
            }
        }
        uiState.error?.let { error -> item { AddProgramErrorBanner(error) } }
        item {
            RepbookCard {
                Text(stringResource(R.string.help_title), style = RepbookTheme.type.bodyBold)
                Text(
                    htmlString(R.string.help_text),
                    style = RepbookTheme.type.secondary.copy(fontSize = 14.sp, lineHeight = 21.sp),
                    color = RepbookTheme.colors.muted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun AddProgramErrorBanner(error: AddProgramError) {
    when (error) {
        is AddProgramError.Invalid -> MessageBanner(MessageKind.Error) {
            Text(stringResource(R.string.fix_these), style = RepbookTheme.type.bodyBold)
            error.errors.forEach { Text("•  $it", style = RepbookTheme.type.body, modifier = Modifier.padding(top = 4.dp)) }
        }
        is AddProgramError.NotJson -> MessageBanner(MessageKind.Error, boldThen(stringResource(R.string.not_json), stringResource(R.string.not_json_detail, error.detail)))
        AddProgramError.TooBig -> MessageBanner(MessageKind.Error, AnnotatedString(stringResource(R.string.file_too_big)))
        AddProgramError.Unreadable -> MessageBanner(MessageKind.Error, AnnotatedString(stringResource(R.string.file_unreadable)))
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddProgramScreenPreview() {
    RepbookTheme {
        AddProgramScreen(
            uiState = AddProgramUiState(error = AddProgramError.Invalid(listOf("Add a \"name\" for the program."))),
            onBack = {}, onChooseFile = {}, onTextChange = {}, onAdd = {}, onLoadExample = {},
        )
    }
}
