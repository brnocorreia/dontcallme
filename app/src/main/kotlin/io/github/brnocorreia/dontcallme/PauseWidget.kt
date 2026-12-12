package io.github.brnocorreia.dontcallme

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Duration
import java.time.Instant

/** Widget com o estado da proteção e um botão para pausar por 1 hora ou encerrar a pausa. */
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
        private val inactive = Look(
            R.string.protection_inactive,
            R.drawable.widget_mascot_alarmed,
            R.color.hero_alarmed_container,
            R.color.hero_alarmed_content,
        )

        fun component(context: Context) = ComponentName(context, PauseWidget::class.java)

        fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.getAppWidgetIds(component(context)).isEmpty()) return
            val protected = isProtectionActive(context)
            val pause = Preferences(context).pause?.takeIf { protected && it.isActive(Instant.now()) }
            manager.updateAppWidget(component(context), views(context, protected, pause))
            if (pause != null) scheduleUpdate(context, pause.end) else cancelUpdate(context)
        }

        private fun views(context: Context, protected: Boolean, pause: Pause?): RemoteViews {
            val look = when {
                !protected -> inactive
                pause != null -> paused
                else -> active
            }
            return RemoteViews(context.packageName, R.layout.pause_widget).apply {
                // As cores vão como recurso, para seguir o tema do aparelho sem o app atualizar.
                setColorStateList(android.R.id.background, "setBackgroundTintList", look.container)
                setImageViewResource(R.id.widget_mascot, look.mascot)
                setTextViewText(R.id.widget_title, context.getString(look.title))
                setColor(R.id.widget_title, "setTextColor", look.content)
                setOnClickPendingIntent(android.R.id.background, openHome(context))

                // Com a hora do fim, o texto não engana se o widget demorar a atualizar.
                setViewVisibility(R.id.widget_subtitle, if (pause != null) View.VISIBLE else View.GONE)
                if (pause != null) {
                    setTextViewText(
                        R.id.widget_subtitle,
                        context.getString(R.string.pause_ends_at, formatTime(context, pause.end)),
                    )
                    setColor(R.id.widget_subtitle, "setTextColor", look.content)
                }

                // Reativar a proteção exige abrir o app, o que o toque no widget já faz.
                setViewVisibility(R.id.widget_button, if (protected) View.VISIBLE else View.GONE)
                setTextViewText(
                    R.id.widget_button,
                    context.getString(if (pause != null) R.string.pause_end else R.string.pause_for_one_hour),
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
