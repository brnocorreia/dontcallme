package io.github.brnocorreia.dontcallme.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.core.view.WindowCompat
import io.github.brnocorreia.dontcallme.R

/** Uma chave por aba: ao trocar depressa, as rotinas de duas abas podem estar na tela ao mesmo tempo. */
private fun stateKey(screen: Screen, routines: Boolean) = if (routines) "${screen.name}/routines" else screen.name

/** [start] só vale ao abrir: ao recriar a tela, fica a aba em que o usuário estava. */
@Composable
fun DontCallMeApp(start: Screen) {
    var current by rememberSaveable { mutableStateOf(start) }
    // Aberta por cima da aba atual, para voltar a ela.
    var routinesOpen by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.undo)
    val undo = remember(scope, undoLabel) { UndoSnackbar(SnackbarHostState(), scope, undoLabel) }
    // Lido uma vez para as duas telas: ao voltar, o Início já tem a lista e mantém a rolagem.
    val history = rememberBlockHistory(undo)
    // Mantém a rolagem de cada tela ao trocar de aba.
    val screenStates = rememberSaveableStateHolder()

    val protection = rememberProtectionState() ?: return

    fun openRoutines() {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        // Sempre abre no começo da lista.
        screenStates.removeState(stateKey(current, routines = true))
        routinesOpen = true
    }

    // O topo do Início tem cor própria, que muda com o estado da proteção.
    val homeIsLight = heroColors(protection.mood).container.luminance() > 0.3f
    StatusBarIcons(dark = if (current == Screen.Home && !routinesOpen) homeIsLight else !isSystemInDarkTheme())

    // Voltar leva ao Início; no Início, sai do app.
    BackHandler(enabled = current != Screen.Home) { current = Screen.Home }
    BackHandler(enabled = routinesOpen) { routinesOpen = false }

    Scaffold(
        bottomBar = {
            NavigationBar(
                current = current,
                mood = protection.mood,
                onSelect = { screen ->
                    if (screen != current || routinesOpen) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    current = screen
                    routinesOpen = false
                },
            )
        },
        // Cada tela cuida do próprio topo.
        contentWindowInsets = WindowInsets(),
    ) { innerPadding ->
        val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
        AnimatedContent(
            targetState = current to routinesOpen,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            transitionSpec = {
                val (from, wasOpen) = initialState
                val (to, isOpen) = targetState
                val direction = if (if (from == to) isOpen && !wasOpen else to > from) 1 else -1
                (fadeIn(fade) + slideInHorizontally(slide) { direction * it / 8 }) togetherWith
                    (fadeOut(fade) + slideOutHorizontally(slide) { -direction * it / 8 })
            },
            label = "tela",
        ) { (screen, routines) ->
            screenStates.SaveableStateProvider(stateKey(screen, routines)) {
                if (routines) {
                    RoutinesScreen(protection.routines, undo, onBack = { routinesOpen = false })
                    return@SaveableStateProvider
                }
                when (screen) {
                    Screen.Home -> HomeScreen(
                        protection = protection,
                        history = history,
                        undo = undo,
                        onOpenHistory = {
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            // Sempre abre no topo, nas ligações mais recentes.
                            screenStates.removeState(Screen.History.name)
                            current = Screen.History
                        },
                        onOpenRoutines = ::openRoutines,
                    )
                    Screen.History -> HistoryScreen(history, undo)
                    Screen.Allowed -> AllowedScreen(undo)
                    Screen.Settings -> SettingsScreen(protection.routines, undo, onOpenRoutines = ::openRoutines)
                }
            }
        }
    }

    history.opened?.let { BlockedCallSheet(it, history) }
}

@Composable
private fun StatusBarIcons(dark: Boolean) {
    val window = LocalActivity.current?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark
    }
}
