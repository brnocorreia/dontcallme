package io.github.brnocorreia.dontcallme

import android.content.Context
import android.text.format.DateFormat
import java.time.Instant
import java.util.Date

/** Hora no formato de 12 ou 24 horas escolhido no aparelho. */
fun formatTime(context: Context, instant: Instant): String =
    DateFormat.getTimeFormat(context).format(Date.from(instant))
