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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.AllowedPattern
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

/** Histórico lido do banco e a ação de liberar, para as telas Início e Histórico. */
class BlockHistory(
    /** Do mais recente ao mais antigo. Nulo enquanto o banco é lido. */
    val calls: List<BlockedCall>?,
    val allowed: List<AllowedPattern>,
    val today: LocalDate,
    val onAllow: (AllowedPattern) -> Unit,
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
    var today by remember { mutableStateOf(LocalDate.now()) }

    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }

    fun allow(pattern: AllowedPattern) {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        undo.launch {
            val dao = database.allowedDao()
            val entry = AllowedEntry(pattern = pattern.value, nickname = null)
            val id = dao.insert(entry)
            if (id == -1L) return@launch null
            Undoable(
                message = resources.getString(R.string.history_allowed_message, formatNumber(pattern.value)),
                undo = { dao.delete(entry.copy(id = id)) },
            )
        }
    }

    return BlockHistory(
        // Espera também os liberados, para não piscar o botão de liberar.
        calls = calls.takeIf { allowed != null },
        allowed = allowed.orEmpty(),
        today = today,
        onAllow = ::allow,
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

/** [index] e [count] são a posição no grupo. [showDay] é para listas sem título de dia. */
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
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = listItemColors(),
        leadingContent = {
            Avatar(seed = number.orEmpty(), label = if (number == null) "?" else areaCode(number))
        },
        supportingContent = {
            Text(
                if (showDay) {
                    stringResource(R.string.history_day_and_time, dayLabel(call.date(), history.today), time)
                } else {
                    time
                },
            )
        },
        trailingContent = number?.let { { AllowAction(it, history.allowed, history.onAllow) } },
        modifier = modifier.listItemSpacing(index, count),
    ) {
        Text(
            text = number?.let(::formatNumber) ?: stringResource(R.string.history_hidden_number),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AllowAction(
    number: String,
    allowed: List<AllowedPattern>,
    onAllow: (AllowedPattern) -> Unit,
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
                onClick = { onAllow(pattern) },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.semantics { contentDescription = description },
            ) {
                Text(stringResource(R.string.history_allow))
            }
        }
    }
}
