package com.andreas.repbook.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreas.repbook.core.backup.BackupService
import com.andreas.repbook.core.backup.ImportResult
import com.andreas.repbook.core.util.Files
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    /** Text pasted into the import field. */
    val importText: String = "",
    val importResult: ImportResult? = null,
    val fileProblem: Files.ReadResult? = null,
    val isWorking: Boolean = false,
)

/** Used by both the "Back up my data" and the "Import backup" screens. */
class BackupViewModel(private val backupService: BackupService) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    /** Builds the backup text, then hands it to [use] (share, save or copy). */
    fun withBackup(use: (String) -> Unit) {
        viewModelScope.launch { use(backupService.export()) }
    }

    fun onImportTextChange(text: String) = _uiState.update { it.copy(importText = text) }

    fun onImportPasted() = import(_uiState.value.importText)

    fun onFileRead(result: Files.ReadResult) {
        when (result) {
            is Files.ReadResult.Text -> import(result.text)
            else -> _uiState.update { it.copy(fileProblem = result, importResult = null) }
        }
    }

    private fun import(text: String) {
        _uiState.update { it.copy(isWorking = true, fileProblem = null, importResult = null) }
        viewModelScope.launch {
            val result = backupService.import(text)
            _uiState.update {
                it.copy(
                    isWorking = false,
                    importResult = result,
                    importText = if (result is ImportResult.Success) "" else it.importText,
                )
            }
        }
    }
}
