package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.PauseControl
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.Weekdays
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.Routine
import io.github.brnocorreia.dontcallme.formatRange
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.launch

private const val NEW_ROUTINE = 0L

/** Na ordem dos calendários do Brasil. */
val WeekDays: List<DayOfWeek> = listOf(DayOfWeek.SUNDAY) + (DayOfWeek.entries - DayOfWeek.SUNDAY)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoutinesScreen(
    routines: List<Routine>,
    undo: UndoSnackbar,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dao = remember(context) { AppDatabase.get(context).routineDao() }

    // Guardado por id, para a edição continuar aberta ao girar a tela.
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    fun add() {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        editingId = NEW_ROUTINE
    }

    /** Também muda a hora em que o bloqueio volta, que a notificação e o widget mostram. */
    suspend fun change(save: suspend () -> Unit) {
        save()
        PauseControl.refresh(context)
    }

    fun remove(routine: Routine) {
        undo.launch {
            change { dao.delete(routine) }
            Undoable(
                message = resources.getString(R.string.routine_removed_message),
                undo = { change { dao.insert(routine) } },
            )
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.routines_title)) },
                subtitle = {
                    if (routines.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                if (routines.any { it.enabled }) R.string.routines_subtitle else R.string.routines_always,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            // Com a lista vazia, o botão fica no meio da tela.
            if (routines.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.routine_add)) },
                    icon = { Icon(painterResource(R.drawable.ic_add), null) },
                    onClick = ::add,
                )
            }
        },
        snackbarHost = { UndoSnackbarHost(undo) },
    ) { innerPadding ->
        if (routines.isEmpty()) {
            EmptyRoutines(onAdd = ::add, modifier = Modifier.padding(innerPadding))
        } else {
            // O espaço no fim impede que o botão de adicionar cubra o último item.
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
            ) {
                itemsIndexed(routines, key = { _, routine -> routine.id }) { index, routine ->
                    RoutineItem(
                        routine = routine,
                        index = index,
                        count = routines.size,
                        onEdit = { editingId = routine.id },
                        onToggle = { enabled ->
                            haptics.performHapticFeedback(
                                if (enabled) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                            )
                            scope.launch { change { dao.update(routine.copy(enabled = enabled)) } }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    editingId?.let { id ->
        RoutineSheet(
            routine = routines.find { it.id == id },
            onSave = { routine ->
                change { if (routine.id == NEW_ROUTINE) dao.insert(routine) else dao.update(routine) }
            },
            onRemove = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                remove(it)
            },
            onDismiss = { editingId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyRoutines(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState(
            title = stringResource(R.string.routines_always),
            description = stringResource(R.string.routines_empty_description),
            mood = Mood.Asleep,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Button(
                onClick = onAdd,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.routine_add), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RoutineItem(
    routine: Routine,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val days = daysLabel(routine.days)
    val ranges = routine.ranges.joinToString(", ") { formatRange(context, it) }
    val title = routine.name ?: days
    SegmentedListItem(
        onClick = onEdit,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = listItemColors(),
        supportingContent = { Text(if (routine.name != null) "$days\n$ranges" else ranges) },
        trailingContent = {
            Switch(
                checked = routine.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = title },
            )
        },
        modifier = modifier.listItemSpacing(index, count),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Acesso às rotinas no Início e em Configurações, com as que estão ligadas. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoutinesItem(routines: List<Routine>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val enabled = routines.filter { it.enabled }
    val summary = if (enabled.isEmpty()) {
        stringResource(R.string.routines_always)
    } else {
        enabled.map { it.name ?: daysLabel(it.days) }.joinToString(", ")
    }
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = listItemColors(),
        leadingContent = { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
        supportingContent = { Text(summary, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        modifier = modifier.listItemSpacing(index = 0, count = 1),
    ) {
        Text(stringResource(R.string.routines_item), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun daysLabel(days: Set<DayOfWeek>): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (days) {
        DayOfWeek.entries.toSet() -> stringResource(R.string.routine_every_day)
        Weekdays -> stringResource(R.string.routine_weekdays)
        DayOfWeek.entries.toSet() - Weekdays -> stringResource(R.string.routine_weekends)
        else -> WeekDays.filter { it in days }
            // Um dia só cabe por extenso.
            .joinToString(", ") {
                it.getDisplayName(if (days.size == 1) TextStyle.FULL else TextStyle.SHORT, locale).removeSuffix(".")
            }
            .replaceFirstChar { it.titlecase(locale) }
    }
}
