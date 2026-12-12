package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.PauseOption
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.formatTime
import java.time.Instant

/** [pausedUntil] é nulo quando não há pausa em vigor. */
@Composable
fun PauseSection(
    pausedUntil: Instant?,
    onPause: (PauseOption) -> Unit,
    onEndPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pausedUntil == null) {
            Text(
                text = stringResource(R.string.pause_title),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PauseOption.entries.forEach { option ->
                    OutlinedButton(onClick = { onPause(option) }) {
                        Text(stringResource(option.label))
                    }
                }
            }
        } else {
            Text(
                text = stringResource(
                    R.string.pause_ends_at,
                    formatTime(LocalContext.current, pausedUntil),
                ),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onEndPause) { Text(stringResource(R.string.pause_end)) }
        }
    }
}

@get:StringRes
private val PauseOption.label: Int
    get() = when (this) {
        PauseOption.ThirtyMinutes -> R.string.pause_thirty_minutes
        PauseOption.OneHour -> R.string.pause_one_hour
        PauseOption.FourHours -> R.string.pause_four_hours
        PauseOption.EndOfDay -> R.string.pause_end_of_day
    }
