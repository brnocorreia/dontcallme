package io.github.brnocorreia.dontcallme.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.CallerInfo
import io.github.brnocorreia.dontcallme.PauseWidget
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.areaCode
import io.github.brnocorreia.dontcallme.data.AllowedEntry
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.BlockedCall
import io.github.brnocorreia.dontcallme.formatDate
import io.github.brnocorreia.dontcallme.formatNumber
import io.github.brnocorreia.dontcallme.formatTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

/** Histórico lido do banco e as ações sobre ele, para as telas Início e Histórico. */
class BlockHistory(
    /** Do mais recente ao mais antigo. Nulo enquanto o banco é lido. */
    val calls: List<BlockedCall>?,
    val allowed: List<AllowedPattern>,
    val today: LocalDate,
    val onAllow: (BlockedCall) -> Unit,
    val onDelete: (BlockedCall) -> Unit,
    /** A ligação com os detalhes abertos, ou nulo. */
    val opened: BlockedCall?,
    val onOpen: (BlockedCall) -> Unit,
    val onClose: () -> Unit,
    val callerInfo: CallerInfoAccess,
)

@Composable
fun rememberBlockHistory(undo: UndoSnackbar): BlockHistory {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val database = remember(context) { AppDatabase.get(context) }
    val calls by remember(database) { database.blockedCallDao().observeAll() }
        .collectAsStateWithLifecycle(null)
    val entries by remember(database) { database.allowedDao().observeAll() }
        .collectAsStateWithLifecycle(null)
    val allowed = remember(entries) { entries?.map { AllowedPattern.fromStored(it.pattern) } }
    // Guardado por id, para os detalhes continuarem abertos ao girar a tela.
    var openedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    val callerInfo = rememberCallerInfoAccess()
    val scope = rememberCoroutineScope()
    // Completa também as ligações bloqueadas antes da permissão.
    LifecycleResumeEffect(callerInfo.granted) {
        val filling = scope.launch { CallerInfo.fillAll(context) }
        onPauseOrDispose { filling.cancel() }
    }

    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }

    fun allow(call: BlockedCall) {
        val pattern = call.number?.let(AllowedPattern::fromReceived) ?: return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        undo.launch {
            val dao = database.allowedDao()
            val entry = AllowedEntry(pattern = pattern.value, nickname = call.name)
            val id = dao.insert(entry)
            if (id == -1L) return@launch null
            Undoable(
                message = resources.getString(R.string.history_allowed_message, formatNumber(pattern.value)),
                undo = { dao.delete(entry.copy(id = id)) },
            )
        }
    }

    fun delete(call: BlockedCall) {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        undo.launch {
            val dao = database.blockedCallDao()
            dao.delete(call)
            PauseWidget.update(context)
            Undoable(
                message = resources.getString(R.string.history_deleted_message),
                undo = {
                    dao.insert(call)
                    PauseWidget.update(context)
                },
            )
        }
    }

    val loaded = calls.takeIf { allowed != null }
    return BlockHistory(
        // Espera também os liberados, para não piscar o botão de liberar.
        calls = loaded,
        allowed = allowed.orEmpty(),
        today = today,
        onAllow = ::allow,
        onDelete = ::delete,
        opened = openedId?.let { id -> loaded?.find { it.id == id } },
        onOpen = { openedId = it.id },
        onClose = { openedId = null },
        callerInfo = callerInfo,
    )
}

@Composable
fun historyCount(count: Int): String = pluralStringResource(R.plurals.history_count, count, count)

@Composable
fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.history_today)
    today.minusDays(1) -> stringResource(R.string.history_yesterday)
    else -> formatDate(LocalContext.current, date)
}

fun BlockedCall.date(): LocalDate =
    Instant.ofEpochMilli(blockedAt).atZone(ZoneId.systemDefault()).toLocalDate()

/** Inicial do nome, DDD ou, sem nenhum dos dois, nulo. */
val BlockedCall.avatarLabel: String?
    get() = when {
        name != null -> initial(name)
        number == null -> "?"
        else -> areaCode(number)
    }

/** Toque para ver os detalhes. [index] e [count] são a posição no grupo. [showDay] é para listas sem título de dia. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockedCallItem(
    call: BlockedCall,
    index: Int,
    count: Int,
    history: BlockHistory,
    modifier: Modifier = Modifier,
    showDay: Boolean = false,
) {
    val number = call.number
    val time = formatTime(LocalContext.current, Instant.ofEpochMilli(call.blockedAt))
    SegmentedListItem(
        onClick = { history.onOpen(call) },
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = listItemColors(),
        leadingContent = {
            Avatar(seed = number.orEmpty(), label = call.avatarLabel)
        },
        supportingContent = {
            val moment = if (showDay) {
                stringResource(R.string.history_day_and_time, dayLabel(call.date(), history.today), time)
            } else {
                time
            }
            Text(if (call.name != null && number != null) "${formatNumber(number)}\n$moment" else moment)
        },
        trailingContent = number?.let { { AllowAction(it, history.allowed, onAllow = { history.onAllow(call) }) } },
        modifier = modifier.listItemSpacing(index, count),
    ) {
        Text(
            text = call.name ?: number?.let(::formatNumber) ?: stringResource(R.string.history_hidden_number),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AllowAction(
    number: String,
    allowed: List<AllowedPattern>,
    onAllow: () -> Unit,
) {
    val pattern = AllowedPattern.fromReceived(number)
    AnimatedContent(
        targetState = allowed.any { it.matches(number) },
        contentAlignment = Alignment.CenterEnd,
        label = "liberar",
    ) { isAllowed ->
        if (isAllowed) {
            Row(
                modifier = Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val color = MaterialTheme.colorScheme.primary
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = color)
                Text(
                    text = stringResource(R.string.history_allowed),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                )
            }
        } else if (pattern != null) {
            val description = stringResource(R.string.history_allow_number, formatNumber(number))
            FilledTonalButton(
                onClick = onAllow,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.semantics { contentDescription = description },
            ) {
                Text(stringResource(R.string.history_allow))
            }
        }
    }
}
