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

/** Dia da semana e data no idioma do aparelho. O ano só aparece quando não é o atual. */
fun formatDate(context: Context, date: LocalDate): String =
    DateUtils.formatDateTime(
        context,
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY,
    )
