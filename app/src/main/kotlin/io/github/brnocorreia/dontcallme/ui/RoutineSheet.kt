package io.github.brnocorreia.dontcallme.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.TimeRange
import io.github.brnocorreia.dontcallme.Weekdays
import io.github.brnocorreia.dontcallme.data.Routine
import io.github.brnocorreia.dontcallme.data.RoutineConverters
import io.github.brnocorreia.dontcallme.formatMinutes
import io.github.brnocorreia.dontcallme.formatRange
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.launch

private const val DAY = 24 * 60
private val DefaultRange = TimeRange(9 * 60, 18 * 60)

private val DaysSaver = Saver<Set<DayOfWeek>, Int>(
    save = { RoutineConverters.daysToBits(it) },
    restore = { RoutineConverters.bitsToDays(it) },
)
private val RangesSaver = Saver<List<TimeRange>, String>(
    save = { RoutineConverters.rangesToText(it) },
    restore = { RoutineConverters.textToRanges(it) },
)

/** Cria ou, se [routine] não for nula, edita e remove. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoutineSheet(
    routine: Routine?,
    onSave: suspend (Routine) -> Unit,
    onRemove: (Routine) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val name = rememberTextFieldState(routine?.name.orEmpty())
    var days by rememberSaveable(stateSaver = DaysSaver) { mutableStateOf(routine?.days ?: Weekdays) }
    var allDay by rememberSaveable { mutableStateOf(routine?.ranges == listOf(TimeRange.AllDay)) }
    // Continuam guardadas com "Dia todo" ligado, para voltarem ao desligar.
    var ranges by rememberSaveable(stateSaver = RangesSaver) {
        mutableStateOf(routine?.ranges?.takeUnless { allDay } ?: listOf(DefaultRange))
    }
    var saving by remember { mutableStateOf(false) }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            onSave(
                Routine(
                    id = routine?.id ?: 0,
                    name = name.text.trim().toString().ifEmpty { null },
                    days = days,
                    ranges = if (allDay) listOf(TimeRange.AllDay) else ranges.sortedBy { it.start },
                    // Editar não liga uma rotina desligada.
                    enabled = routine?.enabled ?: true,
                ),
            )
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            close()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(if (routine == null) R.string.routine_add else R.string.routine_edit),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SheetTextField(
                state = name,
                label = stringResource(R.string.routine_name),
                placeholder = stringResource(R.string.routine_name_example),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
            )
            DaysField(
                days = days,
                onToggle = { day ->
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    days = if (day in days) days - day else days + day
                },
            )
            RangesField(
                ranges = ranges,
                allDay = allDay,
                onAllDayChange = {
                    haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    allDay = it
                },
                onChange = { ranges = it },
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (routine != null) {
                    TextButton(
                        onClick = { close(then = { onRemove(routine) }) },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.remove), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Button(
                    onClick = ::save,
                    enabled = days.isNotEmpty() && !saving,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DaysField(days: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.routine_days))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WeekDays.forEach { day ->
                ToggleButton(
                    checked = day in days,
                    onCheckedChange = { onToggle(day) },
                    colors = ToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = day.getDisplayName(TextStyle.FULL, locale) },
                ) {
                    Text(day.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        if (days.isEmpty()) {
            Text(
                text = stringResource(R.string.routine_days_empty),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RangesField(
    ranges: List<TimeRange>,
    allDay: Boolean,
    onAllDayChange: (Boolean) -> Unit,
    onChange: (List<TimeRange>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(R.string.routine_hours))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(allDay, role = Role.Switch, onValueChange = onAllDayChange)
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.routine_all_day),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = allDay, onCheckedChange = null)
        }
        if (allDay) return@Column
        ranges.forEachIndexed { index, range ->
            RangeRow(
                range = range,
                onChange = { changed -> onChange(ranges.toMutableList().also { it[index] = changed }) },
                onRemove = { onChange(ranges.filterIndexed { other, _ -> other != index }) }.takeIf { ranges.size > 1 },
            )
        }
        TextButton(onClick = { onChange(ranges + rangeAfter(ranges.last())) }, shapes = ButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.padding(end = 8.dp))
            Text(stringResource(R.string.routine_add_range))
        }
    }
}

/** Sugestão para uma nova faixa: uma hora depois da última, com três horas. */
private fun rangeAfter(last: TimeRange) = TimeRange((last.end + 60) % DAY, (last.end + 240) % DAY)

/** Sem [onRemove], é a única faixa. */
@Composable
private fun RangeRow(range: TimeRange, onChange: (TimeRange) -> Unit, onRemove: (() -> Unit)?) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TimeField(R.string.routine_start, range.start, Modifier.weight(1f)) { onChange(range.copy(start = it)) }
            TimeField(R.string.routine_end, range.end, Modifier.weight(1f)) { onChange(range.copy(end = it)) }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.routine_remove_range, formatRange(context, range)),
                    )
                }
            }
        }
        if (range.endsNextDay && range != TimeRange.AllDay) {
            Text(
                text = stringResource(R.string.routine_next_day),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeField(label: Int, minutes: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    val context = LocalContext.current
    var choosing by rememberSaveable { mutableStateOf(false) }
    Surface(
        onClick = { choosing = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.semantics { role = Role.Button },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(formatMinutes(context, minutes), style = MaterialTheme.typography.titleLarge)
        }
    }
    if (!choosing) return

    val time = rememberTimePickerState(minutes / 60, minutes % 60, DateFormat.is24HourFormat(context))
    TimePickerDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) },
        confirmButton = {
            TextButton(
                onClick = {
                    choosing = false
                    onChange(time.hour * 60 + time.minute)
                },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) }
        },
    ) {
        TimePicker(time)
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
