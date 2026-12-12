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

/** Se duas pausas coincidirem, vale a que termina mais tarde. */
fun laterPauseEnd(current: Instant?, new: Instant): Instant =
    if (current != null && current > new) current else new

fun isPaused(pausedUntil: Instant?, now: Instant): Boolean =
    pausedUntil != null && now < pausedUntil
