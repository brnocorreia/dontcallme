package io.github.brnocorreia.dontcallme

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.SQLException
import android.util.Log
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Botões da notificação e do widget, atualização do widget e reinício do aparelho. */
class PauseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> PauseControl.start(context, PauseOption.OneHour.startingAt(ZonedDateTime.now()))
            ACTION_END -> PauseControl.end(context)
            ACTION_SHOW_PAUSE -> launch { PauseNotification.show(context) }
            ACTION_UPDATE_WIDGET -> launch { PauseWidget.render(context) }
            Intent.ACTION_BOOT_COMPLETED -> PauseControl.refresh(context)
        }
    }

    /**
     * Para o que lê o banco. Até [PendingResult.finish], o Android mantém o processo vivo. Uma falha
     * de leitura aqui não pode derrubar o filtro de chamadas, que usa o mesmo processo.
     */
    private fun launch(show: suspend () -> Unit) {
        val result = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                show()
            } catch (e: SQLException) {
                Log.e(TAG, "Falha ao ler o estado do bloqueio", e)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        private const val PREFIX = "io.github.brnocorreia.dontcallme"
        private const val TAG = "PauseReceiver"
        const val ACTION_START = "$PREFIX.START_PAUSE"
        const val ACTION_END = "$PREFIX.END_PAUSE"
        const val ACTION_SHOW_PAUSE = "$PREFIX.SHOW_PAUSE"
        const val ACTION_UPDATE_WIDGET = "$PREFIX.UPDATE_WIDGET"

        fun intent(context: Context, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                0,
                broadcast(context, action),
                PendingIntent.FLAG_IMMUTABLE,
            )

        fun broadcast(context: Context, action: String): Intent =
            Intent(context, PauseReceiver::class.java).setAction(action)
    }
}
