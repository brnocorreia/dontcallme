package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.brnocorreia.dontcallme.BlockNotification
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.data.BlockedCall

/** Todas as ligações bloqueadas, separadas por dia. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    history: BlockHistory,
    undo: UndoSnackbar,
    modifier: Modifier = Modifier,
) {
    val calls = history.calls
    val context = LocalContext.current
    // Aqui estão todos os bloqueios, então as notificações deles já cumpriram o papel.
    LifecycleResumeEffect(context) {
        BlockNotification.cancelAll(context)
        onPauseOrDispose {}
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                subtitle = {
                    Text(
                        text = if (calls.isNullOrEmpty()) "" else historyCount(calls.size),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { UndoSnackbarHost(undo) },
    ) { innerPadding ->
        val content = Modifier.padding(innerPadding)
        when {
            calls == null -> LoadingList(content.padding(16.dp))
            calls.isEmpty() -> Box(content.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.history_empty),
                    description = stringResource(R.string.history_empty_description),
                    mood = Mood.Asleep,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
            else -> CallsByDay(calls, history, content)
        }
    }
}

@Composable
private fun CallsByDay(calls: List<BlockedCall>, history: BlockHistory, modifier: Modifier) {
    val days = remember(calls) { calls.groupBy { it.date() } }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        days.forEach { (date, dayCalls) ->
            item(key = "day_$date", contentType = "day") {
                Text(
                    text = dayLabel(date, history.today),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .animateItem()
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
                        .semantics { heading() },
                )
            }
            itemsIndexed(
                items = dayCalls,
                key = { _, call -> call.id },
                contentType = { _, _ -> "call" },
            ) { index, call ->
                BlockedCallItem(call, index, dayCalls.size, history, Modifier.animateItem())
            }
        }
    }
}
