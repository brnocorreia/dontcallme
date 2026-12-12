package io.github.brnocorreia.dontcallme.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.NumberKind
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.areaCode
import io.github.brnocorreia.dontcallme.data.BlockedCall
import io.github.brnocorreia.dontcallme.formatNumber
import io.github.brnocorreia.dontcallme.formatTime
import io.github.brnocorreia.dontcallme.numberKind
import io.github.brnocorreia.dontcallme.stateOf
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.launch

/** As mais recentes bastam: o total já aparece em destaque. */
private const val MAX_OTHER_CALLS = 3

/** Detalhes de uma ligação bloqueada, com as ações de liberar o número e excluir do histórico. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BlockedCallSheet(call: BlockedCall, history: BlockHistory) {
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val number = call.number

    // Fecha antes, para o aviso com "Desfazer" não ficar atrás.
    fun close(then: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion {
            history.onClose()
            then()
        }
    }

    ModalBottomSheet(onDismissRequest = history.onClose, sheetState = sheet) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Caller(call)

            val sameNumber = history.calls.orEmpty().filter { number != null && it.number == number }
            Row(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Highlight(
                    value = call.time(),
                    label = dayLabel(call.date(), history.today),
                    color = MaterialTheme.colorScheme.primaryContainer,
                )
                if (sameNumber.isNotEmpty()) {
                    Highlight(
                        value = sameNumber.size.toString(),
                        label = pluralStringResource(R.plurals.call_count, sameNumber.size),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    )
                }
            }
            val others = sameNumber.filter { it.id != call.id }.take(MAX_OTHER_CALLS)
            if (others.isNotEmpty()) OtherCalls(others, history.today)
            if (history.callerInfo.shouldOffer) CallerInfoOffer(history.callerInfo.request)

            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val pattern = number?.let(AllowedPattern::fromReceived)
                val canAllow = number != null && pattern != null
                FilledTonalButton(
                    onClick = { close(then = { history.onDelete(call) }) },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .then(if (canAllow) Modifier else Modifier.weight(1f))
                        .heightIn(min = 56.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.history_delete),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (number != null && pattern != null) {
                    val isAllowed = history.allowed.any { it.matches(number) }
                    Button(
                        onClick = { close(then = { history.onAllow(call) }) },
                        enabled = !isAllowed,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                    ) {
                        Text(
                            text = stringResource(if (isAllowed) R.string.history_allowed else R.string.history_allow),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/** Número em destaque e o que se sabe sobre ele. */
@Composable
private fun Caller(call: BlockedCall) {
    val number = call.number
    val area = number?.let(::areaCode)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(
            seed = number.orEmpty(),
            label = call.avatarLabel,
            size = 96.dp,
            textStyle = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = call.name ?: number?.let(::formatNumber) ?: stringResource(R.string.history_hidden_number),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 16.dp)
                .semantics { heading() },
        )
        if (call.name != null && number != null) {
            Text(
                text = formatNumber(number),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val origin = listOfNotNull(
            number?.let(::numberKind)?.let { stringResource(it.label) },
            call.city ?: area?.let(::stateOf),
        )
        if (origin.isNotEmpty()) {
            Text(
                text = origin.joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        // Sem informação da operadora, não há o que mostrar.
        if (number != null) call.verified?.let { Verification(it) }
    }
}

@Composable
private fun Verification(verified: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (verified) colors.primaryContainer else colors.errorContainer,
        shape = CircleShape,
        modifier = Modifier.padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (verified) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp))
            Text(
                text = stringResource(
                    if (verified) R.string.call_verification_passed else R.string.call_verification_failed,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun RowScope.Highlight(value: String, label: String, color: Color) {
    Surface(
        color = color,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
    ) {
        // Lidos juntos pelo leitor de tela.
        Column(
            Modifier
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(value, style = MaterialTheme.typography.headlineLarge)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun OtherCalls(calls: List<BlockedCall>, today: LocalDate) {
    Surface(
        color = if (isSystemInDarkTheme()) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceBright
        },
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.call_others), style = MaterialTheme.typography.titleMedium)
            calls.forEach { call ->
                Row(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        text = dayLabel(call.date(), today),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(call.time(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** Só aparece até a primeira resposta do usuário. */
@Composable
private fun CallerInfoOffer(onRequest: () -> Unit) {
    Surface(
        onClick = onRequest,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.caller_info_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.caller_info_description), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun BlockedCall.time(): String = formatTime(LocalContext.current, Instant.ofEpochMilli(blockedAt))

@get:StringRes
private val NumberKind.label: Int
    get() = when (this) {
        NumberKind.Mobile -> R.string.number_mobile
        NumberKind.Landline -> R.string.number_landline
        NumberKind.TollFree -> R.string.number_toll_free
        NumberKind.Telemarketing -> R.string.number_telemarketing
        NumberKind.Foreign -> R.string.number_foreign
    }
