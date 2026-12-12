package io.github.brnocorreia.dontcallme

import android.content.Context
import io.github.brnocorreia.dontcallme.data.AppDatabase
import io.github.brnocorreia.dontcallme.data.Preferences
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

/** Se o bloqueio vale agora, pela pausa e pelas rotinas. Não considera se a proteção está ativa. */
sealed interface Blocking {
    /** Quando este estado termina sozinho. Nulo se não termina. */
    val until: Instant?

    data class Active(override val until: Instant?) : Blocking

    /** Nada é bloqueado. [resumesAt] é nulo se só o usuário puder reativar. */
    sealed interface Off : Blocking {
        val resumesAt: Instant?
    }

    /** A pausa pode terminar fora do horário das rotinas, e o bloqueio só volta depois. */
    data class Paused(val pause: Pause, override val resumesAt: Instant?) : Off {
        override val until: Instant? get() = pause.end
    }

    data class OffHours(override val resumesAt: Instant) : Off {
        override val until: Instant get() = resumesAt
    }
}

/** A pausa vale mais que as rotinas. */
fun blockingAt(now: ZonedDateTime, pause: Pause?, schedule: Schedule): Blocking {
    if (pause?.isActive(now.toInstant()) == true) {
        return Blocking.Paused(pause, pause.end?.let { schedule.resumesAt(it.atZone(now.zone)).toInstant() })
    }
    val resumesAt = schedule.resumesAt(now)
    return if (resumesAt > now) {
        Blocking.OffHours(resumesAt.toInstant())
    } else {
        Blocking.Active(schedule.blocksUntil(now)?.toInstant())
    }
}

suspend fun currentBlocking(context: Context): Blocking =
    blockingAt(
        now = ZonedDateTime.now(),
        pause = Preferences(context).pause,
        schedule = Schedule(AppDatabase.get(context).routineDao().all()),
    )

/** Emite de novo quando o estado muda, inclusive sozinho. Nada é agendado para religar o bloqueio. */
@OptIn(ExperimentalCoroutinesApi::class)
fun observeBlocking(context: Context): Flow<Blocking> =
    combine(
        Preferences(context).observePause(),
        AppDatabase.get(context).routineDao().observeAll(),
    ) { pause, routines -> pause to Schedule(routines) }
        .transformLatest { (pause, schedule) ->
            while (true) {
                val blocking = blockingAt(ZonedDateTime.now(), pause, schedule)
                emit(blocking)
                val until = blocking.until ?: break
                // O mínimo evita repetir o laço na fração de milissegundo final.
                delay(Duration.between(Instant.now(), until).toMillis().coerceAtLeast(1))
            }
        }
        .distinctUntilChanged()
