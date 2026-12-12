package io.github.brnocorreia.dontcallme.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import io.github.brnocorreia.dontcallme.TimeRange
import java.time.DayOfWeek

/** Dias e horários em que o bloqueio funciona. Cada faixa começa em todos os [days]. */
@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String?,
    val days: Set<DayOfWeek>,
    val ranges: List<TimeRange>,
    val enabled: Boolean = true,
)

/** Também guardam o que está sendo editado quando a tela é recriada. */
object RoutineConverters {
    /** Um bit por dia, a partir de segunda-feira. */
    @TypeConverter
    fun daysToBits(days: Set<DayOfWeek>): Int = days.sumOf { 1 shl it.ordinal }

    @TypeConverter
    fun bitsToDays(bits: Int): Set<DayOfWeek> = DayOfWeek.entries.filterTo(mutableSetOf()) { bits and (1 shl it.ordinal) != 0 }

    /** Minutos desde a meia-noite, como `540-720,840-1080`. */
    @TypeConverter
    fun rangesToText(ranges: List<TimeRange>): String = ranges.joinToString(",") { "${it.start}-${it.end}" }

    @TypeConverter
    fun textToRanges(text: String): List<TimeRange> = text.split(",").map { range ->
        val (start, end) = range.split("-").map(String::toInt)
        TimeRange(start, end)
    }
}
