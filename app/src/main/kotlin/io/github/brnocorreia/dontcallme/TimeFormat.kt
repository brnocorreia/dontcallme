package io.github.brnocorreia.dontcallme

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

/** Hora no formato de 12 ou 24 horas escolhido no aparelho. */
fun formatTime(context: Context, instant: Instant): String =
    DateFormat.getTimeFormat(context).format(Date.from(instant))

/** Frase com a hora em que o bloqueio volta, ou a de que só o usuário o reativa. */
fun formatResume(context: Context, off: Blocking.Off): String =
    off.resumesAt?.let { formatResume(context, it) } ?: context.getString(R.string.pause_endless)

/**
 * O dia só aparece se não for hoje, e nunca como "amanhã": o widget e a notificação continuam na
 * tela depois da meia-noite.
 */
fun formatResume(context: Context, at: Instant): String {
    val time = formatTime(context, at)
    val day = dayIfNotToday(at) ?: return context.getString(R.string.pause_ends_at, time)
    return context.getString(
        R.string.pause_ends_on_day,
        DateUtils.formatDateTime(context, at.toEpochMilli(), dayFlags(day)),
        time,
    )
}

/** Hora, com o dia abreviado se não for hoje. */
fun formatShortMoment(context: Context, at: Instant): String {
    val day = dayIfNotToday(at) ?: return formatTime(context, at)
    return DateUtils.formatDateTime(
        context,
        at.toEpochMilli(),
        dayFlags(day) or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL,
    )
}

/** A meia-noite de hoje para amanhã ainda conta como hoje. */
private fun dayIfNotToday(at: Instant): LocalDate? {
    val moment = at.atZone(ZoneId.systemDefault())
    val tomorrow = LocalDate.now().plusDays(1)
    return moment.toLocalDate().takeIf { moment > tomorrow.atStartOfDay(moment.zone) }
}

/** A partir de uma semana, o dia da semana sozinho seria confundido com o desta. */
private fun dayFlags(day: LocalDate): Int =
    if (day < LocalDate.now().plusDays(7)) {
        DateUtils.FORMAT_SHOW_WEEKDAY
    } else {
        DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE
    }

/** Início e fim, sem o dia. */
fun formatRange(context: Context, range: TimeRange): String =
    if (range == TimeRange.AllDay) {
        context.getString(R.string.routine_all_day)
    } else {
        "${formatMinutes(context, range.start)}–${formatMinutes(context, range.end)}"
    }

/** Hora a partir dos minutos desde a meia-noite. */
fun formatMinutes(context: Context, minutes: Int): String =
    formatTime(context, LocalDate.now().atTime(minutes.toLocalTime()).atZone(ZoneId.systemDefault()).toInstant())

/** Dia da semana e data no idioma do aparelho. O ano só aparece quando não é o atual. */
fun formatDate(context: Context, date: LocalDate): String =
    DateUtils.formatDateTime(
        context,
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY,
    )
