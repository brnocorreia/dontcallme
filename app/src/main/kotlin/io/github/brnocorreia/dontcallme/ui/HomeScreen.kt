package io.github.brnocorreia.dontcallme.ui

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.brnocorreia.dontcallme.Pause
import io.github.brnocorreia.dontcallme.PauseControl
import io.github.brnocorreia.dontcallme.R
import io.github.brnocorreia.dontcallme.Schedule
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.deleteExpired
import java.time.Instant
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val PREVIEW_SIZE = 5

@Composable
fun HomeScreen(
    protection: ProtectionState,
    history: BlockHistory,
    undo: UndoSnackbar,
    onOpenHistory: () -> Unit,
    onOpenRoutines: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val roleManager = remember(context) { context.getSystemService(RoleManager::class.java) }
    val database = remember(context) { AppDatabase.get(context) }
    var requestDenied by rememberSaveable { mutableStateOf(false) }
    var choosingPause by rememberSaveable { mutableStateOf(false) }

    // O filtro também apaga os vencidos, mas só quando bloqueia uma ligação.
    LaunchedEffect(database) { database.blockedCallDao().deleteExpired(Instant.now()) }

    val requestRole = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        val granted = result.resultCode == Activity.RESULT_OK
        requestDenied = !granted
        haptics.performHapticFeedback(
            if (granted) HapticFeedbackType.Confirm else HapticFeedbackType.Reject,
        )
    }

    fun activate() {
        requestRole.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }

    // O Android concede as notificações junto com o papel de filtro e as retira quando o app o
    // perde, justo na hora do aviso. Só continuam se o usuário as permitir antes de ativar.
    // Se ele recusar, a ativação segue igual.
    val requestNotifications = rememberLauncherForActivityResult(RequestPermission()) { activate() }

    val list = rememberLazyListState()
    val hero = rememberHeroState()
    val scope = rememberCoroutineScope()
    val minimized by remember(hero) { derivedStateOf { hero.progress > 0.95f } }
    val expandLabel = stringResource(R.string.hero_expand)

    Box(modifier.fillMaxSize()) {
        Layout(
            modifier = Modifier
                .clipToBounds()
                .nestedScroll(hero.scrollConnection),
            content = {
                StatusHero(
                    mood = protection.mood,
                    state = hero,
                    blocking = protection.blocking,
                    showDefaultApps = requestDenied,
                    onActivate = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onOpenDefaultApps = {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                    },
                    onPause = {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
                        PauseControl.start(context, it.startingAt(ZonedDateTime.now()))
                    },
                    onCustomPause = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        choosingPause = true
                    },
                    onEndPause = {
                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        PauseControl.end(context)
                    },
                    onOpenRoutines = onOpenRoutines,
                    modifier = if (minimized) {
                        Modifier.clickable(onClickLabel = expandLabel) {
                            scope.launch { list.animateScrollToItem(0) }
                            hero.expand()
                        }
                    } else {
                        Modifier
                    },
                )
                LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
                    item(key = "routines") {
                        RoutinesItem(protection.routines, onOpenRoutines, Modifier.padding(top = 16.dp))
                    }
                    historyPreview(history, onOpenHistory)
                }
            },
        ) { (heroMeasurable, listMeasurable), constraints ->
            val top = heroMeasurable.measure(Constraints.fixedWidth(constraints.maxWidth))
            val expandedHeight = top.height + hero.offset
            hero.fitsScreen = expandedHeight <= constraints.maxHeight
            // A lista tem sempre a altura que sobra com o topo minimizado, então só muda de lugar.
            val listHeight = (constraints.maxHeight - (expandedHeight - hero.range).roundToInt()).coerceAtLeast(0)
            val below = listMeasurable.measure(Constraints.fixed(constraints.maxWidth, listHeight))
            layout(constraints.maxWidth, constraints.maxHeight) {
                below.place(0, top.height)
                top.place(0, 0)
            }
        }
        UndoSnackbarHost(undo, Modifier.align(Alignment.BottomCenter))
    }

    if (choosingPause) {
        CustomPauseSheet(
            schedule = remember(protection.routines) { Schedule(protection.routines) },
            onPause = { PauseControl.start(context, Pause(Instant.now().plus(it))) },
            onDismiss = { choosingPause = false },
        )
    }
}

/** As ligações mais recentes. As demais ficam na tela Histórico. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.historyPreview(history: BlockHistory, onOpenHistory: () -> Unit) {
    val calls = history.calls
    if (calls?.isEmpty() == true) {
        // Sem mascote: o do topo já está na tela.
        item(key = "history_empty") {
            EmptyState(
                title = stringResource(R.string.history_empty),
                description = stringResource(R.string.history_empty_description),
                modifier = Modifier
                    .animateItem()
                    .padding(top = 16.dp),
            )
        }
        return
    }
    item(key = "history_title") {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp)) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (calls != null) {
                Text(
                    text = historyCount(calls.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (calls == null) {
        item(key = "history_loading") { LoadingList(Modifier.padding(horizontal = 16.dp)) }
        return
    }
    val recent = calls.take(PREVIEW_SIZE)
    itemsIndexed(recent, key = { _, call -> call.id }, contentType = { _, _ -> "call" }) { index, call ->
        BlockedCallItem(call, index, recent.size, history, Modifier.animateItem(), showDay = true)
    }
    item(key = "history_open") {
        FilledTonalButton(
            onClick = onOpenHistory,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .animateItem()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.history_open), style = MaterialTheme.typography.titleMedium)
        }
    }
}
