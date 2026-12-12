package io.github.brnocorreia.dontcallme

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Duration
import java.time.Instant

/** Notificação silenciosa enquanto o bloqueio está pausado, com o tempo restante. */
object PauseNotification {
    private const val CHANNEL = "pause"

    // De 1 a 3 são do aviso de proteção inativa e dos bloqueios.
    private const val NOTIFICATION_ID = 4

    /** Pede a PauseReceiver, que pode esperar a leitura das rotinas mesmo se quem chama for encerrado. */
    fun update(context: Context) {
        context.sendBroadcast(
            PauseReceiver.broadcast(context, PauseReceiver.ACTION_SHOW_PAUSE)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        )
    }

    /** Só para PauseReceiver. Os demais chamam [update]. */
    suspend fun show(context: Context) {
        // A pausa pode ter sido encerrada durante a espera.
        val paused = currentBlocking(context) as? Blocking.Paused ?: return
        val pause = paused.pause
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.protection_paused),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                // Ficaria uma bolinha no ícone do app durante toda a pausa.
                setShowBadge(false)
            },
        )
        val endsAt = formatResume(context, paused)
        val builder = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_mascot_awake)
            .setColor(context.getColor(R.color.hero_awake_container))
            .setContentTitle(context.getString(R.string.protection_paused))
            .setContentText(endsAt)
            .setOngoing(true)
            .setContentIntent(openHome(context))
            .addAction(
                Notification.Action.Builder(
                    null,
                    context.getString(if (pause.end == null) R.string.pause_resume else R.string.pause_end),
                    PauseReceiver.intent(context, PauseReceiver.ACTION_END),
                ).build(),
            )
        if (pause.end != null && paused.resumesAt != null) {
            builder
                .setWhen(paused.resumesAt.toEpochMilli())
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                // O Android a remove no fim da pausa, sem o app precisar agendar nada.
                .setTimeoutAfter(Duration.between(Instant.now(), pause.end).toMillis().coerceAtLeast(1))
        } else {
            builder.setShowWhen(false)
        }
        // Esta pausa começa sozinha, então a notificação explica o motivo.
        if (pause.emergency) {
            val reason = context.getString(R.string.protection_paused_emergency)
            builder.setStyle(Notification.BigTextStyle().bigText("$endsAt\n$reason"))
        }
        manager.notify(NOTIFICATION_ID, builder.build())
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}

/** Recria a tela para abrir no Início. */
fun openHome(context: Context): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
}
