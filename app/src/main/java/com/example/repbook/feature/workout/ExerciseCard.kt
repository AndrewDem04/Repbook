package com.example.repbook.feature.workout

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.repbook.R
import com.example.repbook.core.designsystem.RepbookCard
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.designsystem.htmlString
import com.example.repbook.core.util.Format

/** Exercise rows and swap chips are indented to line up with the title, past the number badge. */
private val Indent = 40.dp

/** One exercise in the workout: header, "last time", set rows and the swap option. */
@Composable
fun ExerciseCard(
    exercise: ExerciseUi,
    dayColor: Color,
    swapOpen: Boolean,
    onWeightChange: (SetUi, String) -> Unit,
    onRepsChange: (SetUi, String) -> Unit,
    onToggleDone: (SetUi) -> Unit,
    onToggleSwap: () -> Unit,
    onChooseExercise: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RepbookTheme.colors
    val outline by animateColorAsState(if (exercise.isComplete) colors.ok else Color.Transparent, label = "outline")

    RepbookCard(modifier = modifier, border = BorderStroke(2.dp, outline)) {
        ExerciseHeader(exercise, dayColor)

        if (exercise.swappedTo != null) {
            Text(
                htmlString(R.string.using_instead, exercise.swappedTo),
                style = RepbookTheme.type.secondary,
                color = colors.muted,
                modifier = Modifier.padding(start = Indent, top = 6.dp),
            )
        }
        LastTimeText(exercise, Modifier.padding(start = Indent, top = 8.dp, bottom = 2.dp))

        Column(Modifier.padding(start = Indent, top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            exercise.sets.forEach { set ->
                SetRow(
                    set = set,
                    dayColor = dayColor,
                    onWeightChange = { onWeightChange(set, it) },
                    onRepsChange = { onRepsChange(set, it) },
                    onToggleDone = { onToggleDone(set) },
                )
            }
        }

        if (exercise.alternatives.isNotEmpty()) {
            SwapChips(exercise, dayColor, swapOpen, onToggleSwap, onChooseExercise, Modifier.padding(start = Indent, top = 10.dp))
        }
    }
}

@Composable
private fun ExerciseHeader(exercise: ExerciseUi, dayColor: Color) {
    val colors = RepbookTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Number badge, or a check mark when all base sets are done.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp).background(if (exercise.isComplete) colors.ok else dayColor, CircleShape),
        ) {
            Text(
                if (exercise.isComplete) "✓" else exercise.number.toString(),
                style = RepbookTheme.type.label.copy(fontSize = RepbookTheme.type.secondary.fontSize),
                color = Color.White,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(exercise.title, style = RepbookTheme.type.exerciseTitle)
            if (exercise.subtitle.isNotEmpty()) {
                Text(exercise.subtitle, style = RepbookTheme.type.secondary, color = colors.muted)
            }
        }
        // Target: "4 +1 × 10" and "rest 1:30".
        Column(horizontalAlignment = Alignment.End) {
            Text(
                buildAnnotatedString {
                    append(exercise.targetSets.toString())
                    if (exercise.optionalSets > 0) {
                        withStyle(SpanStyle(color = dayColor, fontSize = RepbookTheme.type.secondary.fontSize)) {
                            append("+${exercise.optionalSets}")
                        }
                    }
                    append(" × ${exercise.targetReps}")
                },
                style = RepbookTheme.type.number,
                textAlign = TextAlign.End,
            )
            Text(
                stringResource(R.string.target_rest, Format.clock(exercise.restSeconds)),
                style = RepbookTheme.type.secondary,
                color = colors.muted,
            )
        }
    }
}

/** "Last time (Fri, Nov 13): 14×10 14×10 14×9", or a note that there is none. */
@Composable
private fun LastTimeText(exercise: ExerciseUi, modifier: Modifier) {
    val colors = RepbookTheme.colors
    val last = exercise.lastTime
    if (last == null) {
        Text(stringResource(R.string.no_last_time), style = RepbookTheme.type.secondary, color = colors.muted, modifier = modifier)
        return
    }
    val prefix = stringResource(R.string.last_time, Format.shortDate(last.date))
    Text(
        buildAnnotatedString {
            append(prefix)
            withStyle(RepbookTheme.type.numberSmall.toSpanStyle().copy(color = colors.text)) {
                append(last.sets.joinToString("  ") { Format.set(it.weightKg, it.reps) })
            }
        },
        style = RepbookTheme.type.secondary,
        color = colors.muted,
        modifier = modifier,
    )
}

/** "⇄ Machine taken? Swap exercise", which opens chips: the planned exercise plus each alternative. */
@Composable
private fun SwapChips(
    exercise: ExerciseUi,
    dayColor: Color,
    open: Boolean,
    onToggle: () -> Unit,
    onChoose: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!open) {
        TextLink(stringResource(R.string.swap_exercise), dayColor, onToggle, modifier.testTag("swap-${exercise.number}"))
        return
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Chip(exercise.title, selected = exercise.swappedTo == null, dayColor) { onChoose(null) }
        exercise.alternatives.forEach { alternative ->
            Chip(alternative, selected = exercise.swappedTo == alternative, dayColor) { onChoose(alternative) }
        }
        TextLink(stringResource(R.string.close), dayColor, onToggle)
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, dayColor: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) dayColor else RepbookTheme.colors.chip,
        contentColor = if (selected) Color.White else RepbookTheme.colors.text,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(text, style = RepbookTheme.type.secondary.copy(fontWeight = RepbookTheme.type.button.fontWeight))
        }
    }
}

@Composable
private fun TextLink(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, color = Color.Transparent, contentColor = color, modifier = modifier.heightIn(min = 40.dp)) {
        Box(contentAlignment = Alignment.CenterStart) {
            Text(text, style = RepbookTheme.type.secondary.copy(fontWeight = RepbookTheme.type.button.fontWeight))
        }
    }
}
