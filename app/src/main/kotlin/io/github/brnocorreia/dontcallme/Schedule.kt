package io.github.brnocorreia.dontcallme

import io.github.brnocorreia.dontcallme.data.Routine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Faixa de horário, em minutos desde a meia-noite. Se [end] não vier depois de [start], ela termina
 * no dia seguinte. Com os dois iguais, dura 24 horas.
 */
data class TimeRange(val start: Int, val end: Int) {
    val endsNextDay: Boolean get() = end <= start

    companion object {
        val AllDay = TimeRange(0, 0)
    }
}

/** Quando o bloqueio funciona, somando as rotinas ligadas. Sem nenhuma, ele vale o tempo todo. */
class Schedule(routines: List<Routine>) {
    private val enabled = routines.filter { it.enabled }

    /** [from], se o bloqueio já valer nessa hora, ou o próximo início. */
    fun resumesAt(from: ZonedDateTime): ZonedDateTime {
        if (enabled.isEmpty()) return from
        val next = periodsAround(from).first { it.end > from }
        return maxOf(next.start, from)
    }

    /** Fim do período de bloqueio em que [at] está, ou nulo se ele não tiver fim. */
    fun blocksUntil(at: ZonedDateTime): ZonedDateTime? {
        if (enabled.isEmpty()) return null
        return periodsAround(at).find { at >= it.start && at < it.end }?.end
    }

    /** Da véspera, que pode invadir o dia, até o mesmo dia da outra semana, quando tudo se repete. */
    private fun periodsAround(moment: ZonedDateTime): List<Period> {
        val today = moment.toLocalDate()
        val periods = (-1L..8L).flatMap { offset ->
            val day = today.plusDays(offset)
            enabled.filter { day.dayOfWeek in it.days }.flatMap { it.ranges }.map { it.on(day, moment) }
        }
        return merge(periods)
    }

    private fun TimeRange.on(day: LocalDate, moment: ZonedDateTime) = Period(
        start = day.atTime(start.toLocalTime()).atZone(moment.zone),
        end = day.plusDays(if (endsNextDay) 1 else 0).atTime(end.toLocalTime()).atZone(moment.zone),
    )

    /** Junta os que se tocam, para o fim de um não parecer o fim do bloqueio. */
    private fun merge(periods: List<Period>): List<Period> {
        val merged = mutableListOf<Period>()
        for (period in periods.sortedBy { it.start }) {
            val last = merged.lastOrNull()
            if (last != null && period.start <= last.end) {
                merged[merged.lastIndex] = Period(last.start, maxOf(last.end, period.end))
            } else {
                merged += period
            }
        }
        return merged
    }

    private class Period(val start: ZonedDateTime, val end: ZonedDateTime)
}

/** Minutos desde a meia-noite. */
fun Int.toLocalTime(): LocalTime = LocalTime.of(this / 60, this % 60)

val Weekdays: Set<DayOfWeek> = DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
