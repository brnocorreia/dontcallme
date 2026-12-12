package io.github.brnocorreia.dontcallme

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/** Botões da notificação e do widget, fim da pausa no widget e reinício do aparelho. */
class PauseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> PauseControl.start(context, Pause(PauseOption.OneHour.endFrom(ZonedDateTime.now())))
            ACTION_END -> PauseControl.end(context)
            ACTION_UPDATE_WIDGET -> PauseWidget.update(context)
            Intent.ACTION_BOOT_COMPLETED -> PauseControl.refresh(context)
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
                Intent(context, PauseReceiver::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
