package io.github.brnocorreia.dontcallme

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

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
        // Recria a tela para abrir no Início, onde fica o botão de reativar.
        val openHome = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val text = context.getString(R.string.alert_description)
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_call_block)
                .setContentTitle(context.getString(R.string.protection_inactive))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(
                    PendingIntent.getActivity(context, 0, openHome, PendingIntent.FLAG_IMMUTABLE),
                )
                .setAutoCancel(true)
                .build(),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}
