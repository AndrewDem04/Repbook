package com.example.repbook.feature.importprogram

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.repbook.core.data.ProgramRepository
import com.example.repbook.core.programs.ProgramParseResult
import com.example.repbook.core.programs.ProgramParser
import com.example.repbook.core.util.Files
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What went wrong with the last attempt, if anything. */
sealed interface AddProgramError {
    data class Invalid(val errors: List<String>) : AddProgramError
    data class NotJson(val detail: String) : AddProgramError
    data object TooBig : AddProgramError
    data object Unreadable : AddProgramError
}

data class AddProgramUiState(
    val text: String = "",
    val error: AddProgramError? = null,
)

class AddProgramViewModel(private val programRepository: ProgramRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AddProgramUiState())
    val uiState: StateFlow<AddProgramUiState> = _uiState.asStateFlow()

    fun onTextChange(text: String) = _uiState.update { it.copy(text = text) }

    fun onLoadExample() = _uiState.update { AddProgramUiState(text = programRepository.exampleJson()) }

    /** A file was picked: show its text and try to add it right away, like the web app. */
    fun onFileRead(result: Files.ReadResult, onAdded: (programId: String) -> Unit) {
        when (result) {
            is Files.ReadResult.Text -> {
                _uiState.update { it.copy(text = result.text) }
                onAdd(onAdded)
            }
            Files.ReadResult.TooBig -> _uiState.update { it.copy(error = AddProgramError.TooBig) }
            Files.ReadResult.Unreadable -> _uiState.update { it.copy(error = AddProgramError.Unreadable) }
        }
    }

    /** Validates the text and saves the program if it is valid. Shows up to 8 errors otherwise. */
    fun onAdd(onAdded: (programId: String) -> Unit) {
        when (val result = ProgramParser.parse(_uiState.value.text)) {
            is ProgramParseResult.Success -> viewModelScope.launch {
                val id = programRepository.addImported(result.program)
                _uiState.update { AddProgramUiState() }
                onAdded(id)
            }
            is ProgramParseResult.Invalid ->
                _uiState.update { it.copy(error = AddProgramError.Invalid(result.errors.take(8))) }
            is ProgramParseResult.NotJson ->
                _uiState.update { it.copy(error = AddProgramError.NotJson(result.message)) }
        }
    }
}
