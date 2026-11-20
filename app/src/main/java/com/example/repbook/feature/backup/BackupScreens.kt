package com.example.repbook.feature.backup

import android.content.Context
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.repbook.R
import com.example.repbook.core.backup.ImportResult
import com.example.repbook.core.designsystem.ButtonRow
import com.example.repbook.core.designsystem.ButtonStyle
import com.example.repbook.core.designsystem.MessageBanner
import com.example.repbook.core.designsystem.MessageKind
import com.example.repbook.core.designsystem.PasteCard
import com.example.repbook.core.designsystem.RepbookButton
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.designsystem.ScreenHeader
import com.example.repbook.core.designsystem.ScreenList
import com.example.repbook.core.designsystem.boldThen
import com.example.repbook.core.util.Files
import com.example.repbook.navigation.appViewModel
import java.time.LocalDate

// ---- Back up my data ----

@Composable
fun BackupRoute(onBack: () -> Unit) {
    val viewModel = appViewModel { BackupViewModel(it.backupService) }
    val context = LocalContext.current
    val fileName = "repbook-backup-${LocalDate.now()}.json"
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.withBackup { text ->
                val message = if (Files.writeText(context, uri, text)) R.string.backup_saved else R.string.something_went_wrong
                toast(context, message)
            }
        }
    }
    BackupScreen(
        onBack = onBack,
        onShare = { viewModel.withBackup { Files.shareJson(context, fileName, it) } },
        onSave = { saveFile.launch(fileName) },
        onCopy = {
            viewModel.withBackup {
                Files.copyToClipboard(context, "Repbook backup", it)
                toast(context, R.string.copied)
            }
        },
    )
}

@Composable
fun BackupScreen(onBack: () -> Unit, onShare: () -> Unit, onSave: () -> Unit, onCopy: () -> Unit) {
    ScreenList {
        item {
            ScreenHeader(
                title = stringResource(R.string.backup_title),
                subtitle = stringResource(R.string.backup_subtitle),
                backLabel = stringResource(R.string.back_to, stringResource(R.string.tab_settings)),
                onBack = onBack,
            )
        }
        item {
            ButtonRow {
                RepbookButton(stringResource(R.string.backup_share), onShare, style = ButtonStyle.Primary)
                RepbookButton(stringResource(R.string.backup_save), onSave)
                RepbookButton(stringResource(R.string.copy), onCopy)
            }
        }
    }
}

// ---- Import backup ----

@Composable
fun ImportBackupRoute(onBack: () -> Unit) {
    val viewModel = appViewModel { BackupViewModel(it.backupService) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileRead(Files.readText(context, uri))
    }
    ImportBackupScreen(
        uiState = uiState,
        onBack = onBack,
        onChooseFile = { pickFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        onTextChange = viewModel::onImportTextChange,
        onImport = viewModel::onImportPasted,
    )
}

@Composable
fun ImportBackupScreen(
    uiState: BackupUiState,
    onBack: () -> Unit,
    onChooseFile: () -> Unit,
    onTextChange: (String) -> Unit,
    onImport: () -> Unit,
) {
    ScreenList {
        item {
            ScreenHeader(
                title = stringResource(R.string.import_title),
                subtitle = stringResource(R.string.import_subtitle),
                backLabel = stringResource(R.string.back_to, stringResource(R.string.tab_settings)),
                onBack = onBack,
            )
        }
        item { RepbookButton(stringResource(R.string.import_choose_file), onChooseFile, style = ButtonStyle.Ghost, wide = true) }
        item {
            PasteCard(
                label = stringResource(R.string.import_paste_label),
                text = uiState.importText,
                placeholder = "{ \"format\": \"repbook-backup\", … }",
                onTextChange = onTextChange,
            ) {
                RepbookButton(
                    stringResource(R.string.import_button),
                    onClick = { if (!uiState.isWorking) onImport() },
                    style = ButtonStyle.Primary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        uiState.importResult?.let { result -> item { ImportResultBanner(result) } }
        uiState.fileProblem?.let { problem ->
            item {
                val text = if (problem == Files.ReadResult.TooBig) R.string.file_too_big else R.string.file_unreadable
                MessageBanner(MessageKind.Error, AnnotatedString(stringResource(text)))
            }
        }
    }
}

@Composable
private fun ImportResultBanner(result: ImportResult) {
    when (result) {
        is ImportResult.Success -> MessageBanner(
            MessageKind.Ok,
            AnnotatedString(stringResource(R.string.import_done, result.workoutsAdded, result.programsAdded, result.skipped)),
        )
        is ImportResult.Invalid -> MessageBanner(MessageKind.Error, AnnotatedString(result.message))
        is ImportResult.NotJson -> MessageBanner(
            MessageKind.Error,
            boldThen(stringResource(R.string.not_json), stringResource(R.string.not_json_detail, result.message)),
        )
    }
}

private fun toast(context: Context, message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImportBackupScreenPreview() {
    RepbookTheme {
        ImportBackupScreen(
            uiState = BackupUiState(importResult = ImportResult.Success(workoutsAdded = 24, programsAdded = 1, skipped = 0)),
            onBack = {}, onChooseFile = {}, onTextChange = {}, onImport = {},
        )
    }
}

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Composable
private fun BackupScreenPreview() {
    RepbookTheme { BackupScreen({}, {}, {}, {}) }
}
