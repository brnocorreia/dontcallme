package io.github.brnocorreia.dontcallme

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** Notificação de proteção inativa. Sem a permissão de notificações, o Android a descarta. */
object ProtectionAlert {
    private const val CHANNEL = "protection"
    private const val NOTIFICATION_ID = 1

    fun show(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.alert_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val text = context.getString(R.string.alert_description)
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_mascot)
                .setContentTitle(context.getString(R.string.protection_inactive))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                // No Início fica o botão de reativar.
                .setContentIntent(openHome(context))
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}
