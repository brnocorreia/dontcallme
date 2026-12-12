package io.github.brnocorreia.dontcallme.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Avisos com "Desfazer". [scope] é o do app, para o aviso sobreviver à troca de tela. */
class UndoSnackbar(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope,
    private val undoLabel: String,
) {
    /** Faz a alteração e, se ela devolver um aviso, o mostra no lugar do anterior. */
    fun launch(change: suspend () -> Undoable?) {
        scope.launch {
            val done = change() ?: return@launch
            hostState.currentSnackbarData?.dismiss()
            val result = hostState.showSnackbar(done.message, undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) done.undo()
        }
    }
}

class Undoable(val message: String, val undo: suspend () -> Unit)

@Composable
fun UndoSnackbarHost(undo: UndoSnackbar, modifier: Modifier = Modifier) {
    SnackbarHost(undo.hostState, modifier) { Snackbar(it, shape = RoundedCornerShape(16.dp)) }
}
