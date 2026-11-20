package com.example.repbook.feature.workout

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.repbook.R
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.core.timer.RestTimer
import com.example.repbook.core.util.Format
import kotlinx.coroutines.delay

/**
 * The rest timer bar: "1:24  Rest  [+15 s] [Skip]". At zero it turns green with
 * "Rest over. Next set!" and vibrates once.
 */
@Composable
fun RestBar(
    endsAt: Long,
    onAddTime: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var secondsLeft by remember(endsAt) { mutableIntStateOf(RestTimer.secondsLeft(endsAt, System.currentTimeMillis())) }

    // Recalculate from the end time 4× a second. Vibrate only if we saw it reach zero.
    LaunchedEffect(endsAt) {
        val wasRunning = secondsLeft > 0
        while (true) {
            secondsLeft = RestTimer.secondsLeft(endsAt, System.currentTimeMillis())
            if (secondsLeft == 0) {
                if (wasRunning) vibrateOnce(context)
                break
            }
            delay(250)
        }
    }

    val colors = RepbookTheme.colors
    val over = secondsLeft == 0
    val background = if (over) colors.ok else colors.text
    val content = if (over) Color.White else colors.background

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .background(background, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Text(Format.clock(secondsLeft), style = RepbookTheme.type.clock, color = content)
        Text(
            stringResource(if (over) R.string.rest_over else R.string.rest),
            style = RepbookTheme.type.label,
            color = content.copy(alpha = if (over) 1f else 0.7f),
            modifier = Modifier.weight(1f),
        )
        BarButton(stringResource(R.string.rest_add_15), content, onAddTime)
        BarButton(stringResource(if (over) R.string.close else R.string.rest_skip), content, onStop)
    }
}

@Composable
private fun BarButton(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Color(0x40808080),
        contentColor = color,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(text, style = RepbookTheme.type.label.copy(fontSize = RepbookTheme.type.secondary.fontSize))
        }
    }
}

private fun vibrateOnce(context: Context) {
    val vibrator = context.getSystemService(Vibrator::class.java) ?: return
    vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
}
