package io.github.brnocorreia.dontcallme

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import java.time.Instant
import java.util.Date

/** Hora no formato de 12 ou 24 horas escolhido no aparelho. */
fun formatTime(context: Context, instant: Instant): String =
    DateFormat.getTimeFormat(context).format(Date.from(instant))

/** Data e hora no idioma do aparelho. O ano só aparece quando não é o atual. */
fun formatDateTime(context: Context, instant: Instant): String =
    DateUtils.formatDateTime(
        context,
        instant.toEpochMilli(),
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
    )
