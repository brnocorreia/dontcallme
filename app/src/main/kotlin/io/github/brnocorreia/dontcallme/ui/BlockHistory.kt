package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.AllowedPattern
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.BlockedCall
import io.github.brnocorreia.dontcallme.formatDateTime
import java.time.Instant

/** Itens do histórico, para rolar junto com o resto da tela Início. */
fun LazyListScope.blockHistory(
    calls: List<BlockedCall>,
    allowed: List<AllowedPattern>,
    onAllow: (AllowedPattern) -> Unit,
) {
    item(key = "history_title") {
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { heading() },
        )
    }
    if (calls.isEmpty()) {
        item(key = "history_empty") { EmptyState(stringResource(R.string.history_empty)) }
    }
    items(calls, key = { it.id }) { call -> BlockedCallItem(call, allowed, onAllow) }
}

@Composable
private fun BlockedCallItem(
    call: BlockedCall,
    allowed: List<AllowedPattern>,
    onAllow: (AllowedPattern) -> Unit,
) {
    val number = call.number
    ListItem(
        headlineContent = { Text(number ?: stringResource(R.string.history_hidden_number)) },
        supportingContent = {
            Text(formatDateTime(LocalContext.current, Instant.ofEpochMilli(call.blockedAt)))
        },
        trailingContent = number?.let { { AllowAction(it, allowed, onAllow) } },
    )
}

@Composable
private fun AllowAction(
    number: String,
    allowed: List<AllowedPattern>,
    onAllow: (AllowedPattern) -> Unit,
) {
    if (allowed.any { it.matches(number) }) {
        // Mesmo estilo e recuo do botão, para os dois ficarem alinhados na lista.
        Text(
            text = stringResource(R.string.history_allowed),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(ButtonDefaults.TextButtonContentPadding),
        )
        return
    }
    val pattern = AllowedPattern.fromReceived(number) ?: return
    val description = stringResource(R.string.history_allow_number, number)
    TextButton(
        onClick = { onAllow(pattern) },
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(stringResource(R.string.history_allow))
    }
}
