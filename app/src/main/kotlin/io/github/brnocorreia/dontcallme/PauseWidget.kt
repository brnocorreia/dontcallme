package io.github.brnocorreia.dontcallme

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.SQLException
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.brnocorreia.dontcallme.data.AppDatabase
import java.time.Duration
import java.time.Instant

/** Widget com o estado da proteção, os bloqueios recentes e um botão para pausar por 1 hora ou encerrar a pausa. */
class PauseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = update(context)

    override fun onDisabled(context: Context) = cancelUpdate(context)

    private class Look(
        @param:StringRes val title: Int,
        @param:DrawableRes val mascot: Int,
        @param:ColorRes val container: Int,
        @param:ColorRes val content: Int,
    )

    companion object {
        /** O menor intervalo que o Android aceita sem a permissão de alarme exato. */
        private val UPDATE_WINDOW = Duration.ofMinutes(10)

        private val COUNT_WINDOW = Duration.ofHours(24)

        private const val TAG = "PauseWidget"

        private val active = Look(
            R.string.protection_active,
            R.drawable.widget_mascot_asleep,
            R.color.hero_asleep_container,
            R.color.hero_asleep_content,
        )
        private val paused = Look(
            R.string.protection_paused,
            R.drawable.widget_mascot_awake,
            R.color.hero_awake_container,
            R.color.hero_awake_content,
        )
        private val offHours = Look(
            R.string.off_hours,
            R.drawable.widget_mascot_awake,
            R.color.hero_awake_container,
            R.color.hero_awake_content,
        )
        private val inactive = Look(
            R.string.protection_inactive,
            R.drawable.widget_mascot_alarmed,
            R.color.hero_alarmed_container,
            R.color.hero_alarmed_content,
        )

        fun component(context: Context) = ComponentName(context, PauseWidget::class.java)

        /** Pede a atualização a PauseReceiver, que pode esperar o banco mesmo se quem chama for encerrado. */
        fun update(context: Context) {
            context.sendBroadcast(
                PauseReceiver.broadcast(context, PauseReceiver.ACTION_UPDATE_WIDGET)
                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            )
        }

        /** Só para PauseReceiver. Os demais chamam [update]. */
        suspend fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.getAppWidgetIds(component(context)).isEmpty()) return
            val blocks = recentBlocks(context)
            val protected = isProtectionActive(context)
            val blocking = if (protected) currentBlocking(context) else null
            manager.updateAppWidget(component(context), views(context, blocking, blocks?.size))

            // O texto muda com o estado ou quando o bloqueio mais antigo sai da contagem.
            val oldestLeaves = blocks?.firstOrNull()?.plus(COUNT_WINDOW).takeIf { blocking is Blocking.Active }
            val next = listOfNotNull(blocking?.until, oldestLeaves).minOrNull()
            if (next != null) scheduleUpdate(context, next) else cancelUpdate(context)
        }

        /** Do mais antigo ao mais recente. Nulo se a leitura falhar, o que não pode derrubar o filtro de chamadas. */
        private suspend fun recentBlocks(context: Context): List<Instant>? =
            try {
                AppDatabase.get(context).blockedCallDao()
                    .timesAfter(Instant.now().minus(COUNT_WINDOW).toEpochMilli())
                    .map(Instant::ofEpochMilli)
            } catch (e: SQLException) {
                Log.e(TAG, "Falha ao contar os bloqueios", e)
                null
            }

        /** [blocking] é nulo sem proteção. */
        private fun subtitle(context: Context, blocking: Blocking?, blocks: Int?): String? = when {
            blocking == null -> null
            // Com a hora do fim, o texto não engana se o widget demorar a atualizar.
            blocking is Blocking.Off -> formatResume(context, blocking)
            blocks == null || blocks == 0 -> null
            else -> context.resources.getQuantityString(R.plurals.widget_blocks, blocks, blocks)
        }

        private fun views(context: Context, blocking: Blocking?, blocks: Int?): RemoteViews {
            val look = when (blocking) {
                null -> inactive
                is Blocking.Paused -> paused
                is Blocking.OffHours -> offHours
                is Blocking.Active -> active
            }
            return RemoteViews(context.packageName, R.layout.pause_widget).apply {
                // As cores vão como recurso, para seguir o tema do aparelho sem o app atualizar.
                setColorStateList(android.R.id.background, "setBackgroundTintList", look.container)
                setImageViewResource(R.id.widget_mascot, look.mascot)
                setTextViewText(R.id.widget_title, context.getString(look.title))
                setColor(R.id.widget_title, "setTextColor", look.content)
                setOnClickPendingIntent(android.R.id.background, openHome(context))

                val subtitle = subtitle(context, blocking, blocks)
                setViewVisibility(R.id.widget_subtitle, if (subtitle != null) View.VISIBLE else View.GONE)
                setTextViewText(R.id.widget_subtitle, subtitle)
                setColor(R.id.widget_subtitle, "setTextColor", look.content)

                // Reativar a proteção e mudar as rotinas exigem abrir o app, o que o toque no widget já faz.
                val hasButton = blocking is Blocking.Active || blocking is Blocking.Paused
                setViewVisibility(R.id.widget_button, if (hasButton) View.VISIBLE else View.GONE)
                val pause = (blocking as? Blocking.Paused)?.pause
                setTextViewText(
                    R.id.widget_button,
                    context.getString(
                        when {
                            pause == null -> R.string.pause_for_one_hour
                            pause.end == null -> R.string.pause_resume_short
                            else -> R.string.pause_end
                        },
                    ),
                )
                setColor(R.id.widget_button, "setTextColor", look.container)
                setColorStateList(R.id.widget_button, "setBackgroundTintList", look.content)
                setOnClickPendingIntent(
                    R.id.widget_button,
                    PauseReceiver.intent(
                        context,
                        if (pause != null) PauseReceiver.ACTION_END else PauseReceiver.ACTION_START,
                    ),
                )
            }
        }

        /** Sem acordar o aparelho: com a tela apagada, ninguém vê o widget. */
        private fun scheduleUpdate(context: Context, at: Instant) {
            context.getSystemService(AlarmManager::class.java).setWindow(
                AlarmManager.RTC,
                at.toEpochMilli(),
                UPDATE_WINDOW.toMillis(),
                PauseReceiver.intent(context, PauseReceiver.ACTION_UPDATE_WIDGET),
            )
        }

        private fun cancelUpdate(context: Context) {
            context.getSystemService(AlarmManager::class.java)
                .cancel(PauseReceiver.intent(context, PauseReceiver.ACTION_UPDATE_WIDGET))
        }
    }
}
