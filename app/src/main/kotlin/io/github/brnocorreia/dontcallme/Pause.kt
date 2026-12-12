package io.github.brnocorreia.dontcallme

import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** Durações oferecidas na tela Início. */
enum class PauseOption {
    ThirtyMinutes,
    OneHour,
    FourHours,
    EndOfDay,
    UntilResumed,
    ;

    fun startingAt(now: ZonedDateTime): Pause = Pause(
        when (this) {
            ThirtyMinutes -> now.plus(Duration.ofMinutes(30))
            OneHour -> now.plus(Duration.ofHours(1))
            FourHours -> now.plus(Duration.ofHours(4))
            EndOfDay -> now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            UntilResumed -> null
        }?.toInstant(),
    )
}

/**
 * Sem [end], dura até o usuário reativar o bloqueio. [emergency] indica que ela começou sozinha,
 * por uma ligação para a emergência.
 */
data class Pause(val end: Instant?, val emergency: Boolean = false) {
    fun isActive(now: Instant): Boolean = end == null || now < end
}

/** Se duas pausas coincidirem, vale a que termina mais tarde. A sem fim vale mais que qualquer outra. */
fun laterPause(current: Pause?, new: Pause): Pause = when {
    current == null || new.end == null -> new
    current.end == null || current.end > new.end -> current
    else -> new
}
