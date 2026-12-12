package io.github.brnocorreia.dontcallme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.ProtectionAlert
import io.github.brnocorreia.dontcallme.data.Preferences
import io.github.brnocorreia.dontcallme.isPaused
import io.github.brnocorreia.dontcallme.isProtectionActive
import java.time.Instant

/** Estado da proteção, com o humor que o mascote mostra no Início e na barra. */
data class ProtectionState(val active: Boolean, val pausedUntil: Instant?) {
    val mood: Mood = when {
        !active -> Mood.Alarmed
        pausedUntil != null -> Mood.Awake
        else -> Mood.Asleep
    }
}

@Composable
fun rememberProtectionState(preferences: Preferences): ProtectionState {
    val context = LocalContext.current
    var active by remember { mutableStateOf(isProtectionActive(context)) }
    val pausedUntil by remember(preferences) { preferences.activePause }
        .collectAsStateWithLifecycle(
            preferences.pausedUntil?.takeIf { isPaused(it, Instant.now()) },
        )

    // O filtro pode ser trocado fora do app, então o estado é relido a cada volta.
    LifecycleResumeEffect(context) {
        active = isProtectionActive(context)
        if (active) ProtectionAlert.cancel(context)
        onPauseOrDispose {}
    }
    return ProtectionState(active, pausedUntil)
}
