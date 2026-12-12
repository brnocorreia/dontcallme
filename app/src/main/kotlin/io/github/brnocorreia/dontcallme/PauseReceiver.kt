package io.github.brnocorreia.dontcallme

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Botões da notificação e do widget, atualização do widget e reinício do aparelho. */
class PauseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> PauseControl.start(context, Pause(PauseOption.OneHour.endFrom(ZonedDateTime.now())))
            ACTION_END -> PauseControl.end(context)
            ACTION_UPDATE_WIDGET -> renderWidget(context)
            Intent.ACTION_BOOT_COMPLETED -> PauseControl.refresh(context)
        }
    }

    /** O widget lê o banco. Até [PendingResult.finish], o Android mantém o processo vivo. */
    private fun renderWidget(context: Context) {
        val result = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                PauseWidget.render(context)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        private const val PREFIX = "io.github.brnocorreia.dontcallme"
        const val ACTION_START = "$PREFIX.START_PAUSE"
        const val ACTION_END = "$PREFIX.END_PAUSE"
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
