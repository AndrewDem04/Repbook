package com.andreas.repbook.core.designsystem

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop

/**
 * A text field state that stays in sync with a [value] kept elsewhere (a ViewModel or the database).
 *
 * - What the user types is reported through [onValueChange].
 * - When [value] changes from outside (e.g. "Load an example", tick-to-fill), the field shows it.
 * - Late echoes of what the user typed earlier are ignored, so fast typing is never overwritten.
 *   [isSame] decides when two texts mean the same thing (so "12." isn't replaced by "12").
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit,
    isSame: (String, String) -> Boolean = { a, b -> a == b },
): TextFieldState {
    val state = rememberTextFieldState(value)
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    // Texts typed since the field and [value] last agreed.
    val typedSinceInSync = remember { mutableListOf<String>() }

    LaunchedEffect(value) {
        val typed = state.text.toString()
        when {
            isSame(typed, value) -> typedSinceInSync.clear() // in sync again
            typedSinceInSync.any { isSame(it, value) } -> Unit // an old echo of our own typing
            else -> {
                state.setTextAndPlaceCursorAtEnd(value) // a real change from outside
                typedSinceInSync.clear()
            }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1) // the first value is what we started with, not a change
            .collect { typed ->
                typedSinceInSync += typed
                currentOnValueChange.value(typed)
            }
    }
    return state
}
