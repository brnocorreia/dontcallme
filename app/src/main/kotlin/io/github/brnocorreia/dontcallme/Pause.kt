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
    ;

    fun endFrom(now: ZonedDateTime): Instant = when (this) {
        ThirtyMinutes -> now.plus(Duration.ofMinutes(30))
        OneHour -> now.plus(Duration.ofHours(1))
        FourHours -> now.plus(Duration.ofHours(4))
        EndOfDay -> now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    }.toInstant()
}

/** [emergency] indica que ela começou sozinha, por uma ligação para a emergência. */
data class Pause(val end: Instant, val emergency: Boolean = false) {
    fun isActive(now: Instant): Boolean = now < end
}

/** Se duas pausas coincidirem, vale a que termina mais tarde. */
fun laterPause(current: Pause?, new: Pause): Pause =
    if (current != null && current.end > new.end) current else new
