package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.Blocking
import io.github.brnocorreia.dontcallme.PauseOption
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.formatResume
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

private const val MINUTE = 60_000L

/** Os botões formam um bloco só: cantos redondos por fora e retos por dentro. */
@Composable
fun PauseOptions(content: Color, onPause: (PauseOption) -> Unit, onCustomPause: () -> Unit) {
    val outer = CornerSize(28.dp)
    val inner = CornerSize(8.dp)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.pause_title),
            style = MaterialTheme.typography.titleMedium,
            color = content,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val firstRow = listOf(PauseOption.ThirtyMinutes, PauseOption.OneHour, PauseOption.FourHours)
            firstRow.forEachIndexed { index, option ->
                PauseButton(
                    text = stringResource(option.label),
                    shape = RoundedCornerShape(
                        topStart = if (index == 0) outer else inner,
                        topEnd = if (index == firstRow.lastIndex) outer else inner,
                        bottomEnd = inner,
                        bottomStart = inner,
                    ),
                    content = content,
                    onClick = { onPause(option) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        PauseButton(
            text = stringResource(PauseOption.EndOfDay.label),
            shape = RoundedCornerShape(inner),
            content = content,
            onClick = { onPause(PauseOption.EndOfDay) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            // Com letra grande, só um dos textos pode quebrar em duas linhas.
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PauseButton(
                text = stringResource(R.string.pause_custom),
                shape = RoundedCornerShape(inner, inner, inner, outer),
                content = content,
                onClick = onCustomPause,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            PauseButton(
                text = stringResource(PauseOption.UntilResumed.label),
                shape = RoundedCornerShape(inner, inner, outer, inner),
                content = content,
                onClick = { onPause(PauseOption.UntilResumed) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PauseButton(
    text: String,
    shape: RoundedCornerShape,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = onClick,
        shapes = ButtonShapes(shape = shape, pressedShape = CircleShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = content.copy(alpha = 0.13f),
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun ResumeCountdown(off: Blocking.Off, colors: HeroColors, onEndPause: () -> Unit, onOpenRoutines: () -> Unit) {
    off.resumesAt?.let {
        Text(
            text = remainingTime(it),
            style = MaterialTheme.typography.displayMedium,
            color = colors.content,
        )
    }
    Text(
        text = formatResume(LocalContext.current, off),
        style = MaterialTheme.typography.titleMedium,
        color = colors.content,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(bottom = 16.dp),
    )
    HeroButton(
        text = stringResource(
            when {
                off is Blocking.OffHours -> R.string.routines_open
                off.resumesAt == null -> R.string.pause_resume
                else -> R.string.pause_end
            },
        ),
        content = colors.content,
        container = colors.container,
        onClick = if (off is Blocking.OffHours) onOpenRoutines else onEndPause,
    )
}

/** Tempo até [end], arredondado para cima e atualizado a cada minuto. */
@Composable
fun remainingTime(end: Instant): String {
    fun minutesLeft() = Math.ceilDiv(millisUntil(end), MINUTE).coerceAtLeast(1)

    val minutes by produceState(minutesLeft(), end) {
        while (true) {
            value = minutesLeft()
            val untilNextMinute = millisUntil(end).mod(MINUTE)
            delay(if (untilNextMinute == 0L) MINUTE else untilNextMinute)
        }
    }
    return when {
        minutes < 60 -> stringResource(R.string.pause_remaining_minutes, minutes)
        minutes < 24 * 60 -> stringResource(R.string.pause_remaining_hours, minutes / 60, minutes % 60)
        else -> stringResource(R.string.pause_remaining_days, minutes / (24 * 60), minutes / 60 % 24)
    }
}

private fun millisUntil(end: Instant): Long = Duration.between(Instant.now(), end).toMillis()

@get:StringRes
private val PauseOption.label: Int
    get() = when (this) {
        PauseOption.ThirtyMinutes -> R.string.pause_thirty_minutes
        PauseOption.OneHour -> R.string.pause_one_hour
        PauseOption.FourHours -> R.string.pause_four_hours
        PauseOption.EndOfDay -> R.string.pause_end_of_day
        PauseOption.UntilResumed -> R.string.pause_until_resumed
    }
