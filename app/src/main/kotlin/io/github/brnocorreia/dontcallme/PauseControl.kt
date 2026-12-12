package io.github.brnocorreia.dontcallme

import android.content.Context
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Instant

/** Inicia e encerra a pausa, e mantém em dia o que a mostra fora do app. */
object PauseControl {
    fun start(context: Context, pause: Pause) {
        Preferences(context).startPause(pause)
        refresh(context)
    }

    fun end(context: Context) {
        Preferences(context).endPause()
        refresh(context)
    }

    /**
     * Sem proteção não há o que pausar, e mostrar uma pausa seria falso. Chame também ao mudar as
     * rotinas, que definem quando o bloqueio volta.
     */
    fun refresh(context: Context) {
        val preferences = Preferences(context)
        val paused = preferences.pause?.isActive(Instant.now()) == true
        if (paused && preferences.notifyPause && isProtectionActive(context)) {
            PauseNotification.update(context)
        } else {
            PauseNotification.cancel(context)
        }
        PauseWidget.update(context)
    }

    /**
     * Uma pausa sem fim é fácil de esquecer, então a verificação diária repõe a notificação dela,
     * mesmo que o usuário a tenha dispensado.
     */
    fun remindEndlessPause(context: Context) {
        val pause = Preferences(context).pause
        if (pause != null && pause.end == null) refresh(context)
    }

    /** Não repõe a notificação, que o usuário pode ter dispensado. */
    fun checkProtection(context: Context) {
        if (!isProtectionActive(context)) PauseNotification.cancel(context)
        PauseWidget.update(context)
    }
}
