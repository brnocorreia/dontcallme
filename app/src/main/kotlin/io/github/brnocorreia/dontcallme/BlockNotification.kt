package io.github.brnocorreia.dontcallme

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.brnocorreia.dontcallme.data.BlockedCall

/** Notificação silenciosa a cada bloqueio. Sem a permissão de notificações, o Android a descarta. */
object BlockNotification {
    private const val CHANNEL = "blocked_calls"
    private const val GROUP = "blocked_calls"

    // O 1 é do aviso de proteção inativa. Cada bloqueio se distingue dos outros pela tag.
    private const val SUMMARY_ID = 2
    private const val CALL_ID = 3

    /**
     * As mais antigas saem para dar lugar às novas. Sem isso, os bloqueios chegariam ao limite de
     * notificações por app do Android, que passaria a descartar também o aviso de proteção inativa.
     */
    private const val MAX_CALLS = 8

    fun show(context: Context, call: BlockedCall) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            // Importância baixa: aparece na lista, mas não toca, não vibra e não acende a tela.
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.history_title),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        shownCalls(manager).sortedByDescending { it.postTime }.drop(MAX_CALLS - 1)
            .forEach { manager.cancel(it.tag, it.id) }

        manager.notify(call.tag, CALL_ID, notification(context, call))
        manager.notify(
            SUMMARY_ID,
            builder(context)
                .setContentTitle(context.getString(R.string.history_title))
                .setGroupSummary(true)
                .build(),
        )
    }

    /** Põe o nome na notificação de [call]. Se o usuário já a dispensou, ela não volta. */
    fun update(context: Context, call: BlockedCall) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (call.name != null && shownCalls(manager).any { it.tag == call.tag }) {
            manager.notify(call.tag, CALL_ID, notification(context, call))
        }
    }

    private val BlockedCall.tag: String get() = blockedAt.toString()

    private fun notification(context: Context, call: BlockedCall): Notification {
        val number = call.number?.let(::formatNumber) ?: context.getString(R.string.history_hidden_number)
        val blocked = context.getString(R.string.block_notification_text)
        return builder(context)
            .setContentTitle(call.name ?: number)
            .setContentText(if (call.name == null) blocked else "$number · $blocked")
            .setWhen(call.blockedAt)
            .setShowWhen(true)
            .build()
    }

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        shownCalls(manager).forEach { manager.cancel(it.tag, it.id) }
        manager.cancel(SUMMARY_ID)
    }

    private fun shownCalls(manager: NotificationManager) =
        manager.activeNotifications.filter { it.id == CALL_ID }

    private fun builder(context: Context): Notification.Builder =
        Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_mascot)
            .setGroup(GROUP)
            .setContentIntent(openHistory(context))
            .setAutoCancel(true)

    private fun openHistory(context: Context): PendingIntent {
        // Recria a tela para abrir no Histórico. A ação também separa este toque do que abre o Início.
        val intent = Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_HISTORY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
