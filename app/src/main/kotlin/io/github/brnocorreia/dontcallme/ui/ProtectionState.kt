package io.github.brnocorreia.dontcallme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.brnocorreia.dontcallme.Blocking
import io.github.brnocorreia.dontcallme.ProtectionAlert
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.Routine
import io.github.brnocorreia.dontcallme.isProtectionActive
import io.github.brnocorreia.dontcallme.observeBlocking

/** Estado da proteção, com o humor que o mascote mostra no Início e na barra. */
data class ProtectionState(val active: Boolean, val blocking: Blocking, val routines: List<Routine>) {
    val mood: Mood = when {
        !active -> Mood.Alarmed
        blocking is Blocking.Off -> Mood.Awake
        else -> Mood.Asleep
    }
}

/** Nulo até o banco ser lido, para o app não abrir mostrando um estado errado. */
@Composable
fun rememberProtectionState(): ProtectionState? {
    val context = LocalContext.current
    var active by remember { mutableStateOf(isProtectionActive(context)) }
    val blocking by remember(context) { observeBlocking(context) }.collectAsStateWithLifecycle(null)
    val routines by remember(context) { AppDatabase.get(context).routineDao().observeAll() }
        .collectAsStateWithLifecycle(null)

    // O filtro pode ser trocado fora do app, então o estado é relido a cada volta.
    LifecycleResumeEffect(context) {
        active = isProtectionActive(context)
        if (active) ProtectionAlert.cancel(context)
        onPauseOrDispose {}
    }
    return ProtectionState(active, blocking ?: return null, routines ?: return null)
}
