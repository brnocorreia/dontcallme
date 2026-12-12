package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import io.github.brnocorreia.dontcallme.PauseOption
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.formatTime
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

private const val MINUTE = 60_000L

/** Os quatro botões formam um bloco só: cantos redondos por fora e retos por dentro. */
@Composable
fun PauseOptions(content: Color, onPause: (PauseOption) -> Unit) {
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
            val firstRow = PauseOption.entries - PauseOption.EndOfDay
            firstRow.forEachIndexed { index, option ->
                PauseButton(
                    option = option,
                    shape = RoundedCornerShape(
                        topStart = if (index == 0) outer else inner,
                        topEnd = if (index == firstRow.lastIndex) outer else inner,
                        bottomEnd = inner,
                        bottomStart = inner,
                    ),
                    content = content,
                    onPause = onPause,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        PauseButton(
            option = PauseOption.EndOfDay,
            shape = RoundedCornerShape(inner, inner, outer, outer),
            content = content,
            onPause = onPause,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PauseButton(
    option: PauseOption,
    shape: RoundedCornerShape,
    content: Color,
    onPause: (PauseOption) -> Unit,
    modifier: Modifier,
) {
    Button(
        onClick = { onPause(option) },
        shapes = ButtonShapes(shape = shape, pressedShape = CircleShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = content.copy(alpha = 0.13f),
            contentColor = content,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(stringResource(option.label), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun PauseCountdown(pausedUntil: Instant, colors: HeroColors, onEndPause: () -> Unit) {
    Text(
        text = remainingTime(pausedUntil),
        style = MaterialTheme.typography.displayMedium,
        color = colors.content,
    )
    Text(
        text = stringResource(R.string.pause_ends_at, formatTime(LocalContext.current, pausedUntil)),
        style = MaterialTheme.typography.titleMedium,
        color = colors.content,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(bottom = 16.dp),
    )
    HeroButton(stringResource(R.string.pause_end), colors.content, colors.container, onEndPause)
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
    return if (minutes < 60) {
        stringResource(R.string.pause_remaining_minutes, minutes)
    } else {
        stringResource(R.string.pause_remaining_hours, minutes / 60, minutes % 60)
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
    }
