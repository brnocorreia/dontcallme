package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.Schedule
import io.github.brnocorreia.dontcallme.formatResume
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOUR = 60
private const val DAY = 24 * HOUR
private const val STEP = 5
private const val MAX = 7 * DAY

/** Escolha de uma duração de 5 minutos a 7 dias, com a hora em que o bloqueio volta. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomPauseSheet(schedule: Schedule, onPause: (Duration) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    // Um total só, para os minutos passarem para as horas e as horas para os dias.
    var minutes by rememberSaveable { mutableIntStateOf(2 * HOUR) }
    val now by produceState(ZonedDateTime.now()) {
        while (true) {
            delay(1_000)
            value = ZonedDateTime.now()
        }
    }

    fun change(by: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        minutes = (minutes + by).coerceIn(STEP, MAX)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.pause_custom_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DurationPart(R.string.pause_days, minutes / DAY, DAY, minutes, ::change, Modifier.weight(1f))
                DurationPart(R.string.pause_hours, minutes / HOUR % 24, HOUR, minutes, ::change, Modifier.weight(1f))
                DurationPart(R.string.pause_minutes, minutes % HOUR, STEP, minutes, ::change, Modifier.weight(1f))
            }
            Text(
                text = formatResume(context, schedule.resumesAt(now.plusMinutes(minutes.toLong())).toInstant()),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
                    onPause(Duration.ofMinutes(minutes.toLong()))
                    scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.pause_confirm), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Uma unidade da duração. Os botões somam ou tiram [step] minutos de [total]. */
@Composable
private fun DurationPart(
    label: Int,
    value: Int,
    step: Int,
    total: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(label)
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(20.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepButton(R.drawable.ic_add, stringResource(R.string.pause_increase, name), total < MAX) { onChange(step) }
        // Lidos juntos: "2 Horas".
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value.toString(), style = MaterialTheme.typography.displaySmall)
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StepButton(R.drawable.ic_remove, stringResource(R.string.pause_decrease, name), total - step >= STEP) {
            onChange(-step)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepButton(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.size(48.dp),
    ) {
        Icon(painterResource(icon), description)
    }
}
