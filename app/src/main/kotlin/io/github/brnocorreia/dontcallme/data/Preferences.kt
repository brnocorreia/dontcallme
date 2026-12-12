package io.github.brnocorreia.dontcallme.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.brnocorreia.dontcallme.ReturnWindow
import io.github.brnocorreia.dontcallme.ThemeMode
import io.github.brnocorreia.dontcallme.isPaused
import io.github.brnocorreia.dontcallme.laterPauseEnd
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

    /** Fim da última pausa, que pode já ter passado. Nada é agendado para religar o bloqueio. */
    val pausedUntil: Instant?
        get() = stored.getLong(PAUSED_UNTIL, 0).takeIf { it > 0 }?.let(Instant::ofEpochMilli)

    /** Fim da pausa em vigor, ou nulo. Emite de novo quando ela termina sozinha. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val activePause: Flow<Instant?> = observe(PAUSED_UNTIL) { pausedUntil }
        .transformLatest { end ->
            while (end != null && isPaused(end, Instant.now())) {
                emit(end)
                // O mínimo evita repetir o laço na fração de milissegundo final.
                delay(Duration.between(Instant.now(), end).toMillis().coerceAtLeast(1))
            }
            emit(null)
        }
        .distinctUntilChanged()

    fun pauseUntil(end: Instant) {
        stored.edit { putLong(PAUSED_UNTIL, laterPauseEnd(pausedUntil, end).toEpochMilli()) }
    }

    fun endPause() {
        stored.edit { remove(PAUSED_UNTIL) }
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
        const val RETURN_DAYS = "return_days"
        const val NOTIFY_BLOCKS = "notify_blocks"
        const val NIGHT_MODE = "night_mode"
    }
}
