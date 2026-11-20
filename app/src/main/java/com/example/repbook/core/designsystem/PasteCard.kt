package com.example.repbook.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A card with a label and a large monospace text field, for pasting JSON. [buttons] go below the field. */
@Composable
fun PasteCard(
    label: String,
    text: String,
    placeholder: String,
    onTextChange: (String) -> Unit,
    buttons: @Composable () -> Unit,
) {
    val colors = RepbookTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val textStyle = RepbookTheme.type.numberSmall.copy(fontSize = 12.sp, lineHeight = 18.sp, color = colors.text)

    val state = rememberSyncedTextFieldState(text, onTextChange)

    RepbookCard {
        Text(label, style = RepbookTheme.type.bodyBold, modifier = Modifier.padding(bottom = 8.dp))
        BasicTextField(
            state = state,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.text),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp, max = 420.dp)
                .background(colors.background, shape)
                .border(1.5.dp, colors.line, shape)
                .padding(12.dp),
            decorator = { innerTextField ->
                Box {
                    if (state.text.isEmpty()) Text(placeholder, style = textStyle.copy(color = colors.muted))
                    innerTextField()
                }
            },
        )
        buttons()
    }
}

/** "**Bold part.** The rest" — for messages such as "**This isn't valid JSON.** Unexpected…". */
fun boldThen(bold: String, rest: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
    append(' ')
    append(rest)
}
