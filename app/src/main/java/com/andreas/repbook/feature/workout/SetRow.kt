package com.andreas.repbook.feature.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andreas.repbook.R
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.rememberSyncedTextFieldState
import com.andreas.repbook.core.util.Format
import com.andreas.repbook.core.util.Parse

/**
 * One set: label, weight field, reps field and the done toggle.
 * Optional sets have dashed field borders and the label in the day color.
 */
@Composable
fun SetRow(
    set: SetUi,
    dayColor: Color,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (set.isOptional) stringResource(R.string.optional_label) else stringResource(R.string.set_label, set.setIndex + 1)
    val rowDescription = stringResource(
        R.string.cd_set_row,
        label,
        Format.weight(set.weightKg).ifEmpty { "–" },
        Format.reps(set.reps).ifEmpty { "–" },
        stringResource(if (set.done) R.string.cd_done else R.string.cd_not_done),
    )
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = RepbookTheme.type.label,
            color = if (set.isOptional) dayColor else RepbookTheme.colors.muted,
            modifier = Modifier.width(56.dp),
        )
        NumberField(
            storedText = Format.weight(set.weightKg),
            sameValue = { a, b -> Parse.weight(a) == Parse.weight(b) },
            hint = Format.weight(set.weightHint),
            unit = stringResource(R.string.unit_kg),
            keyboardType = KeyboardType.Decimal,
            dashed = set.isOptional,
            description = stringResource(R.string.cd_weight, set.setIndex + 1),
            onChange = onWeightChange,
            modifier = Modifier.weight(1f),
        )
        NumberField(
            storedText = Format.reps(set.reps),
            sameValue = { a, b -> Parse.reps(a) == Parse.reps(b) },
            hint = Format.reps(set.repsHint),
            unit = stringResource(R.string.unit_reps),
            keyboardType = KeyboardType.Number,
            dashed = set.isOptional,
            description = stringResource(R.string.cd_reps, set.setIndex + 1),
            onChange = onRepsChange,
            modifier = Modifier.weight(1f),
        )
        DoneToggle(done = set.done, description = rowDescription, onClick = onToggleDone)
    }
}

/**
 * A number input that keeps what the user typed (so "12." stays "12." while typing),
 * but shows the stored value when it changes from elsewhere, e.g. tick-to-fill.
 */
@Composable
private fun NumberField(
    storedText: String,
    sameValue: (String, String) -> Boolean,
    hint: String,
    unit: String,
    keyboardType: KeyboardType,
    dashed: Boolean,
    description: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSyncedTextFieldState(storedText, onChange, sameValue)
    val colors = RepbookTheme.colors
    val textStyle = RepbookTheme.type.input.copy(color = colors.text, textAlign = TextAlign.Center)

    BasicTextField(
        state = state,
        // Only digits and a decimal point (or comma), at most 6 characters.
        inputTransformation = {
            if (length > 6 || !asCharSequence().all { it.isDigit() || it == '.' || it == ',' }) revertAllChanges()
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = textStyle,
        cursorBrush = SolidColor(colors.text),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.background)
            .fieldBorder(colors.line, dashed)
            .semantics { contentDescription = description },
        decorator = { innerTextField ->
            Box(Modifier.padding(start = 6.dp, end = 30.dp), contentAlignment = Alignment.Center) {
                if (state.text.isEmpty()) Text(hint, style = textStyle.copy(color = colors.muted.copy(alpha = 0.7f)))
                innerTextField()
            }
            Box(Modifier.fillMaxWidth().padding(end = 8.dp), contentAlignment = Alignment.CenterEnd) {
                Text(unit, fontSize = 11.sp, color = colors.muted)
            }
        },
    )
}

/** 1.5dp border with 10dp corners, dashed for optional sets. */
private fun Modifier.fieldBorder(color: Color, dashed: Boolean): Modifier = drawBehind {
    val width = 1.5.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(10.dp.toPx()),
        style = Stroke(width = width, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null),
    )
}

@Composable
internal fun DoneToggle(done: Boolean, description: String, onClick: () -> Unit) {
    val colors = RepbookTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .clip(shape)
            .background(if (done) colors.ok else Color.Transparent)
            .border(1.5.dp, if (done) colors.ok else colors.line, shape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = description },
    ) {
        Text("✓", style = RepbookTheme.type.bodyBold, color = if (done) Color.White else colors.muted)
    }
}
