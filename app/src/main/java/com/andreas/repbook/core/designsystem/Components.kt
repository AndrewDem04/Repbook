package com.andreas.repbook.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.andreas.repbook.R

/*
 * Shared building blocks from docs/DESIGN.md. Screens combine these; they don't
 * style cards and buttons themselves.
 */

val CardShape = RoundedCornerShape(18.dp)

/** A white (or dark) rounded card. Pass [onClick] to make the whole card tappable. */
@Composable
fun RepbookCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RepbookTheme.colors
    val shadow = if (colors.isDark) modifier else modifier.shadow(1.dp, CardShape, clip = false)
    Surface(
        modifier = shadow.fillMaxWidth(),
        shape = CardShape,
        color = colors.card,
        contentColor = colors.text,
        border = border,
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** Title block at the top of a screen: optional back link, eyebrow, big title, subtitle. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    backLabel: String? = null,
    onBack: () -> Unit = {},
) {
    Column(modifier.padding(top = 22.dp, bottom = 14.dp)) {
        if (backLabel != null) BackLink(backLabel, onBack)
        if (eyebrow != null) Text(eyebrow.uppercase(), style = RepbookTheme.type.eyebrow, color = RepbookTheme.colors.accent)
        Text(title, style = RepbookTheme.type.screenTitle, modifier = Modifier.padding(top = 4.dp))
        if (!subtitle.isNullOrEmpty()) {
            Text(subtitle, style = RepbookTheme.type.body, color = RepbookTheme.colors.muted, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** "← Programs" style link. */
@Composable
fun BackLink(label: String, onClick: () -> Unit, color: Color = Color.Unspecified) {
    Text(
        text = label,
        style = RepbookTheme.type.button,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    )
}

/** Small all-caps heading between sections, e.g. "TRAINING DAYS". */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier, color: Color = RepbookTheme.colors.muted) {
    Text(
        text = text.uppercase(),
        style = RepbookTheme.type.eyebrow.copy(fontSize = 13.sp, letterSpacing = 0.14.em),
        color = color,
        // Screens put 10dp between items, so this adds up to the web app's spacing.
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp),
    )
}

/**
 * A card with a colored left edge: used for programs, days and extras.
 * [number] is the big day number, shown only for training days.
 */
@Composable
fun DayCard(
    title: String,
    meta: String,
    action: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    number: Int? = null,
) {
    RepbookCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(0.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(color))
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (number != null) {
                    Text(
                        number.toString(),
                        style = RepbookTheme.type.clock.copy(fontSize = RepbookTheme.type.screenTitle.fontSize),
                        color = color,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 28.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = RepbookTheme.type.cardTitle)
                    if (meta.isNotEmpty()) Text(meta, style = RepbookTheme.type.secondary, color = RepbookTheme.colors.muted)
                }
                Text(action, style = RepbookTheme.type.button, color = color)
            }
        }
    }
}

/** "Workout in progress" card with a Resume button. */
@Composable
fun ResumeCard(title: String, detail: String, color: Color, onResume: () -> Unit, modifier: Modifier = Modifier) {
    RepbookCard(modifier = modifier, border = BorderStroke(2.dp, color)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = RepbookTheme.type.bodyBold)
                Text(detail, style = RepbookTheme.type.body, color = RepbookTheme.colors.muted)
            }
            RepbookButton(text = stringResource(R.string.resume), onClick = onResume, style = ButtonStyle.Primary, color = color)
        }
    }
}

/** Inline confirmation with a danger border, used for delete and discard. */
@Composable
fun ConfirmCard(
    question: String,
    detail: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RepbookCard(modifier = modifier, border = BorderStroke(2.dp, RepbookTheme.colors.danger)) {
        Text(question, style = RepbookTheme.type.bodyBold)
        Text(detail, style = RepbookTheme.type.body, color = RepbookTheme.colors.muted, modifier = Modifier.padding(top = 4.dp))
        ButtonRow(Modifier.padding(top = 10.dp)) {
            RepbookButton(confirmText, onConfirm, style = ButtonStyle.Danger)
            RepbookButton(cancelText, onCancel)
        }
    }
}

/** Centered message when a list is empty. */
@Composable
fun EmptyState(title: String, text: String, modifier: Modifier = Modifier) {
    RepbookCard(modifier = modifier, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 30.dp)) {
        Text(title, style = RepbookTheme.type.exerciseTitle, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(
            text,
            style = RepbookTheme.type.body,
            color = RepbookTheme.colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

enum class MessageKind { Ok, Error }

/** A tinted message box with a colored left edge, for success and error messages. */
@Composable
fun MessageBanner(
    kind: MessageKind,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RepbookTheme.colors
    val edge = if (kind == MessageKind.Ok) colors.ok else colors.danger
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(edge.copy(alpha = 0.14f).compositeOver(colors.card))
            .height(IntrinsicSize.Min),
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(edge))
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), content = content)
    }
}

/** Shortcut for a banner with one line of text. */
@Composable
fun MessageBanner(kind: MessageKind, text: AnnotatedString, modifier: Modifier = Modifier) {
    MessageBanner(kind, modifier) { Text(text, style = RepbookTheme.type.body.copy(fontSize = RepbookTheme.type.button.fontSize)) }
}

enum class ButtonStyle { Primary, Secondary, Ghost, Danger }

/**
 * The app's button. [color] is used by [ButtonStyle.Primary] (default: accent).
 * [wide] makes it full width and a bit taller, like "Finish workout".
 */
@Composable
fun RepbookButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Secondary,
    color: Color = RepbookTheme.colors.accent,
    wide: Boolean = false,
) {
    val colors = RepbookTheme.colors
    val (background, content) = when (style) {
        ButtonStyle.Primary -> color to Color.White
        ButtonStyle.Secondary -> colors.chip to colors.text
        ButtonStyle.Ghost -> Color.Transparent to colors.text
        ButtonStyle.Danger -> colors.danger to Color.White
    }
    val shape = RoundedCornerShape(if (wide) 14.dp else 12.dp)
    Surface(
        onClick = onClick,
        modifier = (if (wide) modifier.fillMaxWidth() else modifier).heightIn(min = if (wide) 52.dp else 48.dp),
        shape = shape,
        color = background,
        contentColor = content,
        border = if (style == ButtonStyle.Ghost) BorderStroke(1.5.dp, colors.line) else null,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
            Text(
                text,
                style = if (wide) RepbookTheme.type.button.copy(fontSize = RepbookTheme.type.body.fontSize) else RepbookTheme.type.button,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Buttons side by side that wrap to the next line when there is no room. */
@Composable
fun ButtonRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** Vertical gap between stacked cards. */
@Composable
fun CardGap() = Spacer(Modifier.height(10.dp))

// ---- Previews ----

@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFF3F2EE)
@Preview(name = "Dark", showBackground = true, backgroundColor = 0xFF131317, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComponentsPreview() {
    RepbookTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ScreenHeader(title = "Your programs", eyebrow = "Repbook", subtitle = "Pick a program, start a day, log your sets.")
            ResumeCard("Workout in progress", "Day 1 · Chest · Triceps · Shoulders", hexColor("#ff6b4a"), {})
            DayCard("Στήθος · Τρικέφαλοι · Ώμοι", "8 exercises · 25 sets", "Start", hexColor("#3d8bfd"), {}, number = 1)
            SectionHeading("Training days")
            ConfirmCard("Discard this workout?", "Nothing from it will be saved.", "Discard", "Keep going", {}, {})
            MessageBanner(MessageKind.Ok, AnnotatedString("Workout saved."))
            EmptyState("No workouts yet", "Start a day from your program.")
            ButtonRow {
                RepbookButton("Primary", {}, style = ButtonStyle.Primary)
                RepbookButton("Secondary", {})
                RepbookButton("Ghost", {}, style = ButtonStyle.Ghost)
            }
        }
    }
}
