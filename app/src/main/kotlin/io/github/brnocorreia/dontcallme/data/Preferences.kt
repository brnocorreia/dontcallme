package io.github.brnocorreia.dontcallme.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.brnocorreia.dontcallme.Pause
import io.github.brnocorreia.dontcallme.ReturnWindow
import io.github.brnocorreia.dontcallme.ThemeMode
import io.github.brnocorreia.dontcallme.laterPause
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

/** Configurações e pausa. O Android mantém uma só instância do arquivo por processo. */
class Preferences(context: Context) {
    private val stored: SharedPreferences =
        context.applicationContext.getSharedPreferences("preferences", Context.MODE_PRIVATE)

    /** A última pausa, que pode já ter terminado. Nada é agendado para religar o bloqueio. */
    val pause: Pause?
        get() = stored.getLong(PAUSED_UNTIL, 0).takeIf { it > 0 }?.let { end ->
            Pause(Instant.ofEpochMilli(end).takeIf { end != ENDLESS }, stored.getBoolean(EMERGENCY_PAUSE, false))
        }

    /** A pausa em vigor, ou nulo. Emite de novo quando ela termina sozinha. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val activePause: Flow<Pause?> = observe(PAUSED_UNTIL) { pause }
        .transformLatest { pause ->
            if (pause != null && pause.end == null) {
                emit(pause)
                return@transformLatest
            }
            while (pause?.end != null && pause.isActive(Instant.now())) {
                emit(pause)
                // O mínimo evita repetir o laço na fração de milissegundo final.
                delay(Duration.between(Instant.now(), pause.end).toMillis().coerceAtLeast(1))
            }
            emit(null)
        }
        .distinctUntilChanged()

    /** Não encurta uma pausa mais longa em vigor. Chame por PauseControl, que também atualiza a notificação e o widget. */
    fun startPause(new: Pause) {
        val later = laterPause(pause, new)
        stored.edit {
            putLong(PAUSED_UNTIL, later.end?.toEpochMilli() ?: ENDLESS)
            putBoolean(EMERGENCY_PAUSE, later.emergency)
        }
    }

    fun endPause() {
        stored.edit {
            remove(PAUSED_UNTIL)
            remove(EMERGENCY_PAUSE)
        }
    }

    var returnWindow: ReturnWindow
        get() = ReturnWindow.fromDays(stored.getInt(RETURN_DAYS, ReturnWindow.Default.days))
        set(value) = stored.edit { putInt(RETURN_DAYS, value.days) }

    fun observeReturnWindow(): Flow<ReturnWindow> = observe(RETURN_DAYS) { returnWindow }

    /** Não vale para o aviso de proteção inativa, que sempre é enviado. */
    var notifyBlocks: Boolean
        get() = stored.getBoolean(NOTIFY_BLOCKS, true)
        set(value) = stored.edit { putBoolean(NOTIFY_BLOCKS, value) }

    fun observeNotifyBlocks(): Flow<Boolean> = observe(NOTIFY_BLOCKS) { notifyBlocks }

    var notifyPause: Boolean
        get() = stored.getBoolean(NOTIFY_PAUSE, true)
        set(value) = stored.edit { putBoolean(NOTIFY_PAUSE, value) }

    fun observeNotifyPause(): Flow<Boolean> = observe(NOTIFY_PAUSE) { notifyPause }

    /** O usuário recusou mostrar o nome e a cidade de quem liga. */
    var callerInfoDeclined: Boolean
        get() = stored.getBoolean(CALLER_INFO_DECLINED, false)
        set(value) = stored.edit { putBoolean(CALLER_INFO_DECLINED, value) }

    /** Cópia para mostrar a escolha: o Android aplica o tema, mas não informa qual foi escolhido. */
    var theme: ThemeMode
        get() = ThemeMode.fromNightMode(stored.getInt(NIGHT_MODE, ThemeMode.System.nightMode))
        set(value) = stored.edit { putInt(NIGHT_MODE, value.nightMode) }

    fun observeTheme(): Flow<ThemeMode> = observe(NIGHT_MODE) { theme }

    private fun <T> observe(key: String, read: () -> T): Flow<T> =
        callbackFlow {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
                if (changed == key) trySend(Unit)
            }
            stored.registerOnSharedPreferenceChangeListener(listener)
            trySend(Unit)
            awaitClose { stored.unregisterOnSharedPreferenceChangeListener(listener) }
        }.conflate().map { read() }

    private companion object {
        const val PAUSED_UNTIL = "paused_until"

        /** Valor de [PAUSED_UNTIL] em uma pausa sem fim. */
        const val ENDLESS = Long.MAX_VALUE
        const val EMERGENCY_PAUSE = "emergency_pause"
        const val RETURN_DAYS = "return_days"
        const val NOTIFY_BLOCKS = "notify_blocks"
        const val NOTIFY_PAUSE = "notify_pause"
        const val CALLER_INFO_DECLINED = "caller_info_declined"
        const val NIGHT_MODE = "night_mode"
    }
}
